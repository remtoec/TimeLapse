#include "../app/src/main/cpp/sky.hpp"
#include <cassert>
#include <iostream>
using namespace sky;

// Portrait night scene. A stationary branch projects above the sky cutoff.
// A thin, tapering blue streak ends beside a moving star on one exposure.
static Mat frame(const Mat& stars,double offset,bool meteor,double brightness){
    Mat image;
    Mat motion=(Mat_<double>(2,3)<<1,0,offset,0,1,0);
    warpAffine(stars,image,motion,stars.size(),INTER_LINEAR,BORDER_REPLICATE);
    line(image,{834,902},{855,991},Scalar(58,63,69,255),2,LINE_AA);
    line(image,{846,952},{880,914},Scalar(40,46,51,255),1,LINE_AA);
    if(meteor){
        for(int i=0;i<60;i++){
            auto p=[](int k){ return Point(484+cvRound(k*.41),606+k); };
            line(image,p(i),p(i+1),Scalar(7,11+i*.09,24+i*.4,255),1,LINE_AA);
        }
    }
    image.convertTo(image,-1,brightness);
    return image;
}
// Read the JPEG round trip from tripod_jpeg.py and estimate the actual
// transform from the stars rather than providing the injected motion.
static void verifyCompressed(){
    Mat image(1280,960,CV_8UC4),reference;
    for(int quality:{100,98,95,90,85,80}){
        int aligned=0,hits=0,extras=0;
        for(int i=0;i<=8;i++){
            cin.read(reinterpret_cast<char*>(image.data),image.total()*image.elemSize());
            assert(cin.good());
            if(i==0){reference=image.clone();continue;}
            auto match=alignStars(stars(luminance(image),.75),stars(luminance(reference),.75),image.size());
            if(match.H.empty())continue;
            ++aligned;
            for(auto l:detect(streakLight(image),streakLight(reference),match.H,.75,3.)){
                auto mid=(l.a+l.b)*.5f;
                if(i==4 && norm(mid-Point2f(496,636))<24 && norm(l.a-l.b)>25)++hits;
                else ++extras;
            }
        }
        cout<<"JPEG "<<quality<<" aligned "<<aligned<<", meteor "<<hits<<", extras "<<extras<<endl;
        assert(aligned==8 && hits==1 && extras==0);
    }
}

int main(int argc,char** argv){
    setNumThreads(2);
    Mat stars(1280,960,CV_8UC4,Scalar(5,7,13,255));
    RNG rng(74321);
    for(int i=0;i<380;i++){
        int v=rng.uniform(36,185);
        circle(stars,{rng.uniform(1,958),rng.uniform(1,950)},1,Scalar(v,v,v,255),-1,LINE_AA);
    }
    circle(stars,{495,666},1,Scalar(170,210,248,255),-1,LINE_AA);
    if(argc==2 && string(argv[1])=="--verify-jpegs"){
        verifyCompressed();
        return 0;
    }
    if(argc==2 && string(argv[1])=="--generate"){
        for(int i=0;i<=8;i++){
            Mat b=frame(stars,3.5*i,i==4,1.+.05*sin(i));
            cout.write(reinterpret_cast<const char*>(b.data),b.total()*b.elemSize());
        }
        return 0;
    }
    auto base=frame(stars,0,false,1.);
    int branches=0,hits=0,extras=0;
    for(int i=1;i<=8;i++){
        double offset=3.5*i;
        auto src=frame(stars,offset,i==4,1.+.05*sin(i));
        Mat h=(Mat_<double>(3,3)<<1,0,-offset,0,1,0,0,0,1);
        auto lines=detect(streakLight(src),streakLight(base),h,.75,3.);
        bool meteor=false,branch=false;
        for(auto l:lines){
            auto mid=(l.a+l.b)*.5f;
            if(mid.x>803 && mid.y>884)branch=true;
            else if(i==4 && norm(mid-Point2f(496,636))<24 && norm(l.a-l.b)>25)meteor=true;
            else extras++;
        }
        hits+=meteor;
        branches+=branch;
    }
    cout<<"Tripod: branch frames "<<branches<<"/8, meteor "<<hits<<"/1, other lines "<<extras<<endl;
    assert(branches==0 && hits==1 && extras==0);
    // A changing patch of bright sky must not set the threshold across the frame.
    Mat quiet(960,720,CV_8U,Scalar(8)),variable=quiet.clone();
    rectangle(variable,{20,20},{300,500},Scalar(220),FILLED);
    line(variable,{461,400},{480,460},Scalar(14),1,LINE_AA);
    auto isolated=detect(variable,quiet,Mat::eye(3,3,CV_64F),.75,3.);
    cout<<"Variable sky: "<<isolated.size()<<" lines"<<endl;
    assert(isolated.size()==1 && norm((isolated[0].a+isolated[0].b)*.5f-Point2f(470,430))<18);
    Mat reference(480,640,CV_8U,Scalar(10)),cross=reference.clone();
    line(cross,{235,150},{365,260},Scalar(185),2);
    line(cross,{235,260},{365,150},Scalar(120),2);
    auto both=detect(cross,reference,Mat::eye(3,3,CV_64F),.75,3.);
    bool positive=false,negative=false;
    for(const auto& l:both){
        const auto d=l.b-l.a;
        if(norm(d)>90){
            positive|=d.x*d.y>0;
            negative|=d.x*d.y<0;
        }
    }
    assert(positive && negative);
}
