#pragma once
#include <opencv2/calib3d.hpp>
#include <opencv2/imgproc.hpp>
#include <algorithm>
#include <array>
#include <numeric>
#include <map>

namespace sky {
using namespace cv;
using namespace std;
using Stars=vector<Point2f>;

inline Mat luminance(const Mat& src){
    Mat g;
    cvtColor(src,g,COLOR_RGBA2GRAY);
    return g;
}

// Height at image centre and signed right-minus-left height, in image fractions.
// Reuse column limits across rows and avoid a full-resolution mask on export.
struct SkyCut {
    vector<int> bottom;
    int rows=0;
    SkyCut(Size size,double centre,double tilt):bottom(size.width){
        for(int x=0;x<size.width;x++){
            double h=clamp(centre+tilt*((x+.5)/size.width-.5),0.,1.);
            bottom[x]=int(h*size.height);
            rows=max(rows,bottom[x]);
        }
    }
    void clearGround(Mat& gray) const {
        int top=*min_element(bottom.begin(),bottom.end());
        for(int y=top;y<rows;y++){
            auto row=gray.ptr<uchar>(y);
            for(int x=0;x<gray.cols;x++)if(y>=bottom[x])row[x]=0;
        }
        if(rows<gray.rows)gray.rowRange(rows,gray.rows).setTo(0);
    }
    void stats(const Mat& gray,Scalar& avg,Scalar& sd) const {
        if(!rows){avg=sd=Scalar();return;}
        auto area=gray.rowRange(0,rows);
        if(bottom.front()==bottom.back())meanStdDev(area,avg,sd);
        else{
            Mat mask(area.size(),CV_8U,Scalar(255));
            clearGround(mask);
            meanStdDev(area,avg,sd,mask);
        }
    }
};

// Background-subtracted local maxima with intensity-weighted subpixel centres.
inline Stars stars(const Mat& gray, double horizon,double tilt=0){
    Mat smooth,bg,peak;
    GaussianBlur(gray,smooth,Size(3,3),.7);
    GaussianBlur(gray,bg,Size(13,13),3);
    subtract(smooth,bg,smooth);
    dilate(smooth,peak,Mat());
    Scalar avg,sd;
    SkyCut cut(gray.size(),horizon,tilt);
    int rows=cut.rows;
    cut.stats(smooth,avg,sd);
    double threshold=max(5.,avg[0]+sd[0]*2);
    vector<pair<float,Point2f>> found;
    for(int y=3;y<rows-3;y++) for(int x=3;x<gray.cols-3;x++){
        int value=smooth.at<uchar>(y,x);
        if(value<threshold || y+3>=cut.bottom[x] || peak.at<uchar>(y,x)!=value)continue;
        double sx=0,sy=0,w=0,xx=0,yy=0,xy=0;
        int count=0;
        for(int j=-3;j<=3;j++) for(int i=-3;i<=3;i++){
            int v=int(gray.at<uchar>(y+j,x+i))-bg.at<uchar>(y,x)-2;
            if(v<=0)continue;
            if(v>value*.22)count++;
            w+=v;sx+=i*v;sy+=j*v;xx+=i*i*v;yy+=j*j*v;xy+=i*j*v;
        }
        if(count<3 || count>32 || !w || hypot(xx-yy,2*xy)>.65*(xx+yy))continue;
        found.emplace_back(value,Point2f(x+sx/w,y+sy/w));
    }
    sort(found.begin(),found.end(),[](auto&a,auto&b){return a.first>b.first;});
    Stars out;
    for(auto& p:found){
        if(none_of(out.begin(),out.end(),[&](Point2f q){return norm(q-p.second)<5;})) out.push_back(p.second);
        if(out.size()==350)break;
    }
    return out;
}

struct Triangle { int a,b,c;float side; };
using Hash=multimap<pair<int,int>,Triangle>;
inline Hash triangles(const Stars& p){
    Hash hash;
    for(int i=0;i<int(p.size());i++){
        vector<pair<float,int>> near;
        for(int j=0;j<int(p.size());j++)if(i!=j)near.emplace_back(norm(p[i]-p[j]),j);
        int n=min(7,int(near.size()));
        partial_sort(near.begin(),near.begin()+n,near.end());
        for(int j=0;j<n;j++)for(int k=j+1;k<n;k++){
            int b=near[j].second,c=near[k].second;
            float u=near[j].first,v=near[k].first,w=norm(p[b]-p[c]);
            if(u<10 || w<v || u+v<w*1.06)continue;
            hash.emplace(make_pair(cvRound(40*u/w),cvRound(40*v/w)),Triangle{i,b,c,w});
        }
    }
    return hash;
}

struct Match { Mat H; int inliers=0;double fraction=0,error=0,overlap=0; };
inline Match alignStars(const Stars& src,const Stars& ref,Size size){
    if(min(src.size(),ref.size())<10)return {};
    Mat votes=Mat::zeros(int(src.size()),int(ref.size()),CV_32S);
    auto table=triangles(ref);
    for(auto& [key,t]:triangles(src)){
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
            auto r=table.equal_range({key.first+i,key.second+j});
            for(auto it=r.first;it!=r.second;++it){
                auto q=it->second;
                if(abs(q.side/t.side-1)>.25)continue;
                votes.at<int>(t.a,q.a)++;votes.at<int>(t.b,q.b)++;votes.at<int>(t.c,q.c)++;
            }
        }
    }
    Stars a,b;
    for(int i=0;i<votes.rows;i++){
        Point p,q;double best;
        minMaxLoc(votes.row(i),nullptr,&best,nullptr,&p);
        minMaxLoc(votes.col(p.x),nullptr,nullptr,nullptr,&q);
        if(best>=2 && q.y==i){a.push_back(src[i]);b.push_back(ref[p.x]);}
    }
    if(a.size()<10)return {};
    Mat H=findHomography(a,b,RANSAC,2.,noArray(),4000,.999);
    if(H.empty())return {};
    // Rematch geometrically before final robust fit.
    Stars projected;
    perspectiveTransform(src,projected,H);
    a.clear();b.clear();
    for(size_t i=0;i<src.size();i++){
        double distance=3;Point2f match;
        for(auto q:ref)if(norm(q-projected[i])<distance){distance=norm(q-projected[i]);match=q;}
        if(distance<3){a.push_back(src[i]);b.push_back(match);}
    }
    if(a.size()<10)return {};
    Mat in;
    H=findHomography(a,b,RANSAC,1.6,in);
    if(H.empty() || !checkRange(H))return {};
    perspectiveTransform(a,projected,H);
    vector<double> errors;
    for(int i=0;i<in.rows;i++)if(in.at<uchar>(i))errors.push_back(norm(projected[i]-b[i]));
    sort(errors.begin(),errors.end());
    float w=size.width,h=size.height;
    Stars box={{0,0},{w,0},{w,h},{0,h}},mapped,intersection;
    perspectiveTransform(box,mapped,H);
    if(!isContourConvex(mapped) || contourArea(mapped,true)<.55*w*h || contourArea(mapped)>1.8*w*h)return {};
    double overlap=intersectConvexConvex(box,mapped,intersection)/(w*h);
    int n=errors.size();
    if(n<10 || n<a.size()*.55 || overlap<.28 || errors[n/2]>1)return {};
    return {H,n,double(n)/a.size(),errors[n/2],overlap};
}

// Keep the registration luminance independent of the blue-sensitive line pass.
// Android RGBA bitmaps store blue at channel 2. Export still uses the source RGB.
inline Mat streakLight(const Mat& rgba){
    Mat gray=luminance(rgba),blue;
    extractChannel(rgba,blue,2);
    addWeighted(gray,.5,blue,.5,0,blue);
    max(gray,blue,gray);
    return gray;
}

struct Line { Point2f a,b;double score; };
inline vector<Line> detect(const Mat& src,const Mat& ref,const Mat& H,double horizon,double sensitivity,double tilt=0){
    Mat base,res,low,mask;
    warpPerspective(ref,base,H,src.size(),INTER_LINEAR|WARP_INVERSE_MAP,BORDER_CONSTANT,Scalar(255));
    subtract(src,base,res);
    // First remove stars in sky coordinates.
    blur(res,low,Size(25,25));
    subtract(res,low,res);
    // Then compare local bright ridges in the *original camera coordinates*.
    // High-pass both inputs before subtraction to tolerate background offsets.
    // Reuse the warp and blur buffers. A 1 px neighborhood allows small camera jitter.
    blur(ref,low,Size(25,25));
    subtract(ref,low,base);
    dilate(base,base,Mat());
    blur(src,low,Size(25,25));
    subtract(src,low,low);
    subtract(low,base,low);
    min(res,low,res);
    Mat residual=res;
    GaussianBlur(residual,low,Size(3,3),.65);
    res=low;
    mask=base;
    SkyCut(src.size(),horizon,tilt).clearGround(res);
    // Estimate noise on overlapping neighbourhoods. A bright cloud or lamp
    // should not raise the threshold across an otherwise dark sky. Winsorize
    // the samples only for estimation, preserving the full signal for scoring.
    constexpr int tile=128;
    Mat limits((res.rows+tile-1)/tile,(res.cols+tile-1)/tile,CV_64F);
    Mat noise;
    for(int y=0;y<res.rows;y+=tile)for(int x=0;x<res.cols;x+=tile){
        const Rect bounds(Point(),res.size());
        const Rect roi=Rect(x,y,tile,tile)&bounds;
        min(res(Rect(x-tile/2,y-tile/2,tile*2,tile*2)&bounds),Scalar(16),noise);
        Scalar avg,sd;
        meanStdDev(noise,avg,sd);
        double limit=max(clamp(sensitivity-1.25,1.5,6.),avg[0]+sensitivity*sd[0]);
        limits.at<double>(y/tile,x/tile)=limit;
        threshold(res(roi),mask(roi),limit,255,THRESH_BINARY);
    }
    vector<Vec4i> segments;
    HoughLinesP(mask,segments,1,CV_PI/720,16,max(18,src.cols/55),8);
    vector<Line> out;
    for(auto l:segments){
        Point a(l[0],l[1]),b(l[2],l[3]);
        Point2f m=(a+b)*.5;
        bool duplicate=false;
        for(auto& prev:out){
            auto d=prev.b-prev.a;
            Point2f direction=b-a;
            // Short Hough fragments can tilt a few degrees on the same ridge.
            // Merge contained fragments but retain lines crossing at a distinct angle.
            const double minLength=min(norm(d),norm(direction));
            const double angleTolerance=clamp(8./minLength,.12,.25);
            if(abs(d.cross(direction))<angleTolerance*norm(d)*norm(direction) &&
               abs(d.cross(m-prev.a))/norm(d)<7 && norm(m-(prev.a+prev.b)*.5)<(norm(d)+norm(direction))*.55)
                duplicate=true;
        }
        if(duplicate)continue;
        LineIterator it(res,a,b);
        const double limit=limits.at<double>(int(m.y)/tile,int(m.x)/tile);
        int lit=0;double signal=0;
        for(int i=0;i<it.count;i++,++it){int v=**it;lit+=mask.at<uchar>(it.pos())!=0;signal+=v;}
        double coverage=double(lit)/it.count;
        if(coverage<.48)continue;
        // A thin luminous ridge must fall away on both sides, unlike a cloud edge.
        Point2f normal=Point2f(a.y-b.y,b.x-a.x)*(7.0/norm(b-a));
        int ridge=0;
        for(int i=1;i<=20;i++){
            Point2f p=Point2f(a)+Point2f(b-a)*(i/21.f);
            // A cloud edge can turn into a narrow line after background subtraction.
            // Require the original exposure to be brighter than both flanks as well.
            auto peak=[&](const Mat& image){
                auto sample=[&](Point q){return Rect(Point(),image.size()).contains(q)?image.at<uchar>(q):0;};
                return sample(p)-max(sample(p+normal),sample(p-normal));
            };
            if(peak(residual)>limit*.55 && peak(src)>limit*.55 && peak(ref)<max(3.,peak(src)*.7))ridge++;
        }
        if(ridge<13)continue;
        out.push_back({a,b,min(.96,.45*coverage+.25*min(1.,norm(b-a)/100)+.3*min(1.,signal/it.count/limit/4))});
        if(out.size()==40)break;
    }
    return out;
}
}

namespace sky {
// JPEG working space is assumed sRGB. Keep a 16-bit linear lookup for the
// optional light blend while storing only the cropped signal as 8-bit sRGB.
struct Transfer {
    array<double,256> linear{};
    array<uchar,65536> srgb{};
    Transfer(){
        for(int i=0;i<256;i++){
            double u=i/255.;
            linear[i]=u<=.04045?u/12.92:pow((u+.055)/1.055,2.4);
        }
        for(int i=0;i<65536;i++){
            double u=i/65535.;
            srgb[i]=saturate_cast<uchar>(255.*(u<=.0031308?12.92*u:1.055*pow(u,1./2.4)-.055));
        }
    }
    uchar encode(double v)const{return srgb[cvRound(clamp(v,0.,1.)*65535)];}
};
// H maps source to reference. Only pixels near the selected segment can change.
inline void composite(Mat& dst,const Mat& base,const Mat& src,const Mat& H,
                      Point2f a,Point2f b,double radius,double gain,double horizon,int blend,double tilt=0){
    SkyCut cut(src.size(),horizon,tilt);
    static const Transfer transfer;
    Point2f d=b-a;
    if(d.dot(d)<1)return;
    Stars corners={{a.x-float(radius),a.y-float(radius)},{a.x+float(radius),a.y+float(radius)},
                   {b.x-float(radius),b.y-float(radius)},{b.x+float(radius),b.y+float(radius)}};
    Rect region=boundingRect(corners)&Rect(Point(),src.size());
    if(region.empty())return;
    Mat T=(Mat_<double>(3,3)<<1,0,region.x,0,1,region.y,0,0,1);
    Mat local=H*T;
    Mat ref;
    warpPerspective(base,ref,local,region.size(),INTER_LINEAR|WARP_INVERSE_MAP,BORDER_CONSTANT,Scalar::all(255));
    Mat signal(region.size(),CV_8UC4,Scalar::all(0));
    // Estimate additive sky offset away from the line, per channel.
    Scalar offset=mean(src(region))-mean(ref);
    for(int c=0;c<3;c++)offset[c]=clamp(offset[c],-12.,12.);
    for(int y=0;y<region.height;y++)for(int x=0;x<region.width;x++){
        Point2f p(x+region.x,y+region.y);
        if(p.y>=cut.bottom[int(p.x)])continue;
        auto projection=a+d*clamp((p-a).dot(d)/d.dot(d),0.f,1.f);
        double distance=norm(p-projection)/radius;
        if(distance>=1)continue;
        auto s=src.at<Vec4b>(int(p.y),int(p.x)),r=ref.at<Vec4b>(y,x);
        double alpha=gain*min(1.,(1-distance)*1.8);
        for(int c=0;c<3;c++){
            if(blend==3){
                int adjusted=clamp(cvRound(s[c]-offset[c]-3),0,255);
                signal.at<Vec4b>(y,x)[c]=transfer.encode((transfer.linear[adjusted]-transfer.linear[r[c]])*alpha);
            }else signal.at<Vec4b>(y,x)[c]=saturate_cast<uchar>((s[c]-r[c]-offset[c]-3)*alpha);
        }
    }
    Stars warped;
    perspectiveTransform(corners,warped,H);
    Rect box=boundingRect(warped)&Rect(0,0,dst.cols,cut.rows);
    if(box.empty())return;
    T.at<double>(0,2)=-box.x;T.at<double>(1,2)=-box.y;
    Mat layer;
    warpPerspective(signal,layer,T*local,box.size());
    for(int y=0;y<box.height;y++)for(int x=0;x<box.width;x++){
        if(y+box.y>=cut.bottom[x+box.x])continue;
        auto& out=dst.at<Vec4b>(y+box.y,x+box.x);
        auto s=layer.at<Vec4b>(y,x);
        for(int c=0;c<3;c++){
            if(blend==2 || blend==4)out[c]=max(out[c],s[c]);
            else if(blend==3){
                double background=transfer.linear[out[c]];
                out[c]=transfer.encode(background+(1.-background)*transfer.linear[s[c]]);
            }else out[c]=saturate_cast<uchar>(out[c]+s[c]*(blend==1?1-out[c]/255.:1.));
        }
        // Premultiplied alpha: compositing over black reproduces the extracted
        // residual exactly, with no opaque rectangle around the line.
        if(blend==4)out[3]=max({out[0],out[1],out[2]});
    }
}
}

namespace sky {
// Decay the excess above the stationary photo. Never fade the landscape.
inline void trail(Mat& acc,const Mat& base,const Mat& frame,double horizon,
                  double decay,int threshold,double opacity,int kind,double tilt=0,const vector<double>& strokes={}){
    SkyCut cut(acc.size(),horizon,tilt);
    int end=cut.rows;
    // Paint at most 128 rows per worker. Kept lines are drawn last with value zero.
    CV_Assert(strokes.size()%5==0);
    parallel_for_(Range(0,(end+127)/128),[&](Range range){
        Mat mask;
        for(int y=range.start*128;y<min(end,range.end*128);y++){
            if(!strokes.empty() && y%128==0){
                mask.create(min(128,end-y),acc.cols,CV_8U);
                mask.setTo(0);
                for(size_t k=0;k<strokes.size();k+=5){
                    int radius=clamp(cvRound(abs(strokes[k+4])),1,4096);
                    if(max(strokes[k+1],strokes[k+3])+radius<y ||
                       min(strokes[k+1],strokes[k+3])-radius>=y+mask.rows)continue;
                    line(mask,{cvRound(strokes[k]),cvRound(strokes[k+1])-y},
                        {cvRound(strokes[k+2]),cvRound(strokes[k+3])-y},
                        Scalar(strokes[k+4]>0?255:0),2*radius,LINE_8);
                }
            }
            auto blocked=mask.empty()?nullptr:mask.ptr<uchar>(y%128);
            auto row=acc.ptr<Vec4b>(y);
            auto original=base.ptr<Vec4b>(y);
            auto src=frame.ptr<Vec4b>(y);
            for(int x=0;x<acc.cols;x++){
                if(y>=cut.bottom[x])continue;
                auto b=original[x],f=(blocked && blocked[x])?b:src[x];
                int signal=0,prev=0;
                for(int c=0;c<3;c++){
                    signal+=f[c]-b[c];prev+=row[x][c]-b[c];
                }
                for(int c=0;c<3;c++){
                    int d=max(0,int(row[x][c])-b[c]);
                    int old=decay<0?max(0,d-int(ceil(-decay))):int(d*decay);
                    int v=signal>3*threshold?cvRound((f[c]-b[c])*opacity):0;
                    if(kind==1)row[x][c]=saturate_cast<uchar>(b[c]+(signal>prev?v:old));
                    else row[x][c]=saturate_cast<uchar>(b[c]+max(old,v));
                }
            }
        }
    });
}
}

namespace sky {
// A bounded running average. Reject large departures from the reference and
// use a one-byte sample count per pixel so a gap does not darken sky edges.
inline void denoise(Mat& out,const Mat& base,const Mat& src,Mat& counts,
                    const Mat& H,double horizon,bool ground,double tilt=0){
    Mat inverse=H.inv();
    SkyCut cut(out.size(),horizon,tilt);
    int limit=cut.rows;
    for(int y=0;y<out.rows;y+=128){
        int height=min(128,out.rows-y);
        Mat tile;
        if(y<limit){
            Mat T=(Mat_<double>(3,3)<<1,0,0,0,1,y,0,0,1);
            warpPerspective(src,tile,inverse*T,Size(out.cols,height),INTER_LINEAR|WARP_INVERSE_MAP);
        }
        for(int j=0;j<height;j++){
            bool sky=y+j<limit;
            if(!sky && !ground)continue;
            auto b=base.ptr<Vec4b>(y+j);
            auto dst=out.ptr<Vec4b>(y+j);
            auto aligned=sky?tile.ptr<Vec4b>(j):nullptr;
            auto fixed=src.ptr<Vec4b>(y+j);
            auto n=counts.ptr<uchar>(y+j);
            for(int x=0;x<out.cols;x++){
                bool celestial=y+j<cut.bottom[x];
                if(!celestial && !ground)continue;
                auto f=celestial?aligned:fixed;
                if(f[x][3]<255)continue;
                int delta=0;
                for(int c=0;c<3;c++)delta=max(delta,abs(f[x][c]-b[x][c]));
                if(delta>18)continue;
                int weight=n[x]+1;
                for(int c=0;c<3;c++)dst[x][c]=(dst[x][c]*weight+f[x][c]+(weight+1)/2)/(weight+1);
                n[x]++;
            }
        }
    }
}
}

namespace sky {
// Each tile is in reference coordinates. Alpha zero means missing data,
// including source landscape that would otherwise warp above the horizon.
inline void prepareSample(const Mat& src,Mat tile,int y,const Mat& H,double horizon,double tilt,bool ground){
    SkyCut cut(src.size(),horizon,tilt);
    Mat shift=(Mat_<double>(3,3)<<1,0,0,0,1,y,0,0,1);
    Mat inverse=H.inv()*shift;
    warpPerspective(src,tile,inverse,tile.size(),INTER_LINEAR|WARP_INVERSE_MAP);
    const auto m=inverse.ptr<double>();
    for(int j=0;j<tile.rows;j++){
        auto p=tile.ptr<Vec4b>(j);
        for(int x=0;x<tile.cols;x++){
            if(y+j>=cut.bottom[x]){
                if(ground)p[x]=src.at<Vec4b>(y+j,x);
                else p[x][3]=0;
                continue;
            }
            double w=m[6]*x+m[7]*j+m[8];
            double u=(m[0]*x+m[1]*j+m[2])/w,v=(m[3]*x+m[4]*j+m[5])/w;
            if(!(u>=0 && u<=src.cols-1 && v>=0 && v<=src.rows-1)
                || ceil(v)>=min(cut.bottom[int(u)],cut.bottom[int(ceil(u))]))p[x][3]=0;
        }
    }
}

inline int middle(int* values,int n){
    sort(values,values+n);
    return (values[n/2]+values[(n-1)/2]+1)/2;
}
// At most eight neighbours plus the original pixel. Use median absolute
// deviation to estimate sigma without letting a single streak inflate it.
inline void robustTile(Mat dst,const Vec4b* samples,int count,bool clip){
    CV_Assert(count>=2 && count<=8 && dst.type()==CV_8UC4);
    for(int y=0;y<dst.rows;y++){
        auto row=dst.ptr<Vec4b>(y);
        for(int x=0;x<dst.cols;x++){
            Vec4b valid[9]={row[x]};
            int n=1;
            for(int k=0;k<count;k++){
                auto p=samples[k*dst.total()+y*dst.cols+x];
                if(p[3]==255)valid[n++]=p;
            }
            if(n<3)continue;
            for(int c=0;c<3;c++){
                int values[9];
                for(int i=0;i<n;i++)values[i]=valid[i][c];
                int median=middle(values,n);
                if(!clip){ row[x][c]=median;continue; }
                int deviations[9];
                for(int i=0;i<n;i++)deviations[i]=abs(values[i]-median);
                double limit=max(3.,2.5*1.4826*middle(deviations,n));
                int sum=0,used=0;
                for(int i=0;i<n;i++)if(abs(values[i]-median)<=limit){sum+=values[i];used++;}
                row[x][c]=used?(sum+used/2)/used:median;
            }
        }
    }
}
}

namespace sky {
// Blend only on the sky side. The fixed landscape below the mask is untouched.
// The path and width are normalized to survive changes in preview resolution.
inline void featherSky(Mat& dst,const Mat& base,double horizon,double tilt,
                       const vector<Point2f>& path,double width,int mode){
    CV_Assert(dst.type()==CV_8UC4 && base.type()==CV_8UC4 && base.size()==dst.size());
    if(!(width>0 && width<=.1))return;
    SkyCut cut(dst.size(),horizon,tilt);
    size_t next=1;
    const double span=max(1.,width*dst.rows);
    for(int x=0;x<dst.cols;x++){
        double u=(x+.5)/dst.cols;
        double end=cut.bottom[x];
        if(path.size()>=2){
            while(next+1<path.size() && path[next].x<u)next++;
            const auto a=path[next-1],b=path[next];
            double t=b.x>a.x?clamp((u-a.x)/(b.x-a.x),0.,1.):0;
            end=min(end,(a.y+t*(b.y-a.y))*dst.rows);
        }
        for(int y=max(0,int(floor(end-span)));y<end;y++){
            double t=clamp((end-y-.5)/span,0.,1.);
            double weight=t*t*(3-2*t);
            auto& p=dst.at<Vec4b>(y,x);
            Vec4b bg=mode==4?Vec4b(0,0,0,0):mode==2?Vec4b(0,0,0,255):base.at<Vec4b>(y,x);
            for(int c=0;c<4;c++)p[c]=saturate_cast<uchar>(bg[c]+weight*(p[c]-bg[c]));
        }
    }
}
}
