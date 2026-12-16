#include "../app/src/main/cpp/sky.hpp"
#include <iostream>
#include <cassert>
using namespace sky;
int main(){
    setNumThreads(2);
    {
        Mat base(4,6,CV_8UC4,Scalar(20,25,200,255)),out=base.clone();
        Mat samples(12,6,CV_8UC4,Scalar(21,30,40,255));
        samples.rowRange(4,8).setTo(Scalar(23,32,41,255));
        samples.rowRange(8,12).setTo(Scalar(180,240,42,255));
        samples.col(0).setTo(Scalar(0,0,0,0));
        robustTile(out,samples.ptr<Vec4b>(),3,false);
        assert(out.at<Vec4b>(0,1)==Vec4b(22,31,42,255));
        assert(out.at<Vec4b>(0,0)==base.at<Vec4b>(0,0));
        out=base.clone();robustTile(out,samples.ptr<Vec4b>(),3,true);
        assert(out.at<Vec4b>(0,1)==Vec4b(21,29,41,255));
        Mat h=(Mat_<double>(3,3)<<1,0,0,0,1,-1,0,0,1);
        prepareSample(base,out,0,h,.5,0,true);
        assert(out.at<Vec4b>(1,2)[3]==0);
        assert(out.at<Vec4b>(2,2)==base.at<Vec4b>(2,2));
    }
    for(int scale:{1,2}){
        Mat dst(200*scale,100*scale,CV_8UC4,Scalar(200,100,40,255));
        Mat fixed(dst.size(),CV_8UC4,Scalar(20,20,20,255));
        featherSky(dst,fixed,.75,.2,{{0,.5},{1,.5}},.1,0);
        assert(dst.at<Vec4b>(90*scale,40)[0]>=101 && dst.at<Vec4b>(90*scale,40)[0]<111);
        assert(dst.at<Vec4b>(100*scale,40)[0]==200);
        assert(dst.at<Vec4b>(79*scale,40)[0]==200);
        dst.setTo(Scalar(200,100,40,255));
        featherSky(dst,fixed,.75,.2,{},.1,4);
        assert(dst.at<Vec4b>(129*scale,0)[3]<3);
        assert(dst.at<Vec4b>(129*scale,99*scale)[3]==255);
        assert(dst.at<Vec4b>(120*scale,0)[0]<=dst.at<Vec4b>(120*scale,0)[3]);
    }
    {
        Mat base(300,120,CV_8UC4,Scalar(11,11,11,255)),frame=base.clone();
        line(frame,{50,12},{50,260},Scalar(190,190,190,255),3);
        line(frame,{42,128},{58,128},Scalar(220,220,220,255));
        frame.at<Vec4b>(126,60)=Vec4b(99,99,99,255);
        vector<double> mask={50,12,50,260,4,42,128,58,128,-1};
        for(int kind:{0,1})for(double decay:{1.,.5}){
            Mat acc=base.clone();acc.at<Vec4b>(132,50)=Vec4b(111,111,111,255);
            trail(acc,base,frame,.95,decay,0,1,kind,0,mask);
            assert(acc.at<Vec4b>(128,50)[0]==220);
            assert(acc.at<Vec4b>(132,50)[0]==11+int(100*decay));
            assert(acc.at<Vec4b>(126,60)[0]==99);
            for(int y:{12,80,126,130,255,256,260})assert(acc.at<Vec4b>(y,50)[0]==11);
        }
    }
    RNG rng(731);
    Mat ref(972,1296,CV_8U,Scalar(18));
    for(int i=0;i<650;i++)circle(ref,{rng.uniform(4,1290),rng.uniform(4,695)},1,Scalar(rng.uniform(90,250)),-1);
    GaussianBlur(ref,ref,Size(5,5),.85);
    Mat K=(Mat_<double>(3,3)<<850,0,648,0,850,486,0,0,1),R;
    Rodrigues(Vec3d(.008,.023,.018),R);
    Mat known=K*R*K.inv(),src;
    warpPerspective(ref,src,known,ref.size(),INTER_LINEAR,BORDER_CONSTANT,Scalar(18));
    Mat noise(src.size(),CV_16S);
    rng.fill(noise,RNG::NORMAL,0,2);
    add(src,noise,src,noArray(),CV_8U);
    line(src,{180,200},{410,230},Scalar(175),2);
    line(src,{550,500},{700,480},Scalar(44),1);
    auto a=stars(src,.74),b=stars(ref,.74);
    auto match=alignStars(a,b,ref.size());
    cout<<a.size()<<" stars, "<<match.inliers<<" inliers, median "<<match.error<<", overlap "<<match.overlap<<endl;
    assert(match.inliers>100 && match.error<.5);
    auto lines=detect(src,ref,match.H,.74,2.8);
    for(auto l:lines)cout<<l.a<<" "<<l.b<<" "<<l.score<<endl;
    assert(lines.size()==2);
    Mat base(300,400,CV_8UC4,Scalar(20,20,20,255)),photo=base.clone(),dst=base.clone();
    line(photo,{100,50},{100,250},Scalar(180,120,80,255),2);
    composite(dst,base,photo,Mat::eye(3,3,CV_64F),{100,50},{100,250},10,1,.7,0);
    assert(dst.at<Vec4b>(120,100)[0]>dst.at<Vec4b>(120,100)[1]);
    assert(norm(dst.rowRange(210,300),base.rowRange(210,300))==0);
    Mat transparent=Mat::zeros(base.size(),base.type());
    Mat black(base.size(),base.type(),Scalar(0,0,0,255));
    Mat linear=base.clone();
    for(int mode:{2,3,4}){
        auto& image=mode==2?black:mode==3?linear:transparent;
        composite(image,base,photo,Mat::eye(3,3,CV_64F),{100,50},{100,250},10,1,.7,mode);
    }
    assert(norm(linear.rowRange(210,300),base.rowRange(210,300))==0);
    assert(linear.at<Vec4b>(120,100)[0]>linear.at<Vec4b>(120,100)[1]);
    assert(transparent.at<Vec4b>(120,100)[3]>0);
    for(int y=0;y<base.rows;y++)for(int x=0;x<base.cols;x++){
        auto p=transparent.at<Vec4b>(y,x);
        assert(p[3]==max({p[0],p[1],p[2]}));
        for(int c=0;c<3;c++)assert(p[c]==black.at<Vec4b>(y,x)[c]);
        if(x<90 || x>110 || y>=210)assert(p[3]==0);
    }
    dst=base.clone();
    trail(dst,base,photo,.7,1,4,1,0);
    assert(dst.at<Vec4b>(120,100)[0]==180);
    trail(dst,base,base,.7,.5,4,1,0);
    assert(dst.at<Vec4b>(120,100)[0]==100);
    assert(norm(dst.rowRange(210,300),base.rowRange(210,300))==0);
    Mat counts=Mat::zeros(base.size(),CV_8U);
    dst=base.clone();
    Mat sample(base.size(),base.type(),Scalar(26,26,26,255));
    denoise(dst,base,sample,counts,Mat::eye(3,3,CV_64F),.7,false);
    assert(dst.at<Vec4b>(1,1)[0]==23 && dst.at<Vec4b>(290,1)[0]==20);
    assert(alignStars({},b,ref.size()).H.empty());
}
