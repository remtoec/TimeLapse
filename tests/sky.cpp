#include "../app/src/main/cpp/sky.hpp"
#include <iostream>
#include <cassert>
using namespace sky;
int main(){
    setNumThreads(2);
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
