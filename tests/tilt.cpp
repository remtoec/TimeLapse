#include "../app/src/main/cpp/sky.hpp"
#include <cassert>
#include <iostream>
using namespace sky;
int main(){
    Mat base(200,400,CV_8UC4,Scalar(10,10,10,255)), lit(base.size(),base.type(),Scalar(26,26,26,255));
    Mat out=base.clone(), identity=Mat::eye(3,3,CV_64F);
    auto red=[&](int x){return out.at<Vec4b>(100,x)[0];};
    trail(out,base,lit,.5,1,0,1,0,.6);
    assert(red(40)==10 && red(360)==26);
    out=base.clone();
    Mat counts=Mat::zeros(out.size(),CV_8U);
    denoise(out,base,lit,counts,identity,.5,false,-.6);
    assert(red(40)==18 && red(360)==10);
    out=base.clone();
    line(lit,{15,100},{385,100},Scalar(240,240,240,255),2);
    composite(out,base,lit,identity,{15,100},{385,100},5,1,.5,0,.6);
    assert(red(40)==10 && red(360)>150);
    Mat a=luminance(base),b=a.clone();
    line(b,{30,100},{120,100},Scalar(220),2);
    line(b,{280,100},{370,100},Scalar(220),2);
    for(double sign:{1.,-1.}){
        auto hits=detect(b,a,identity,.5,3,.6*sign);
        assert(!hits.empty());
        for(auto h:hits)assert((h.a.x-200)*sign>0 && (h.b.x-200)*sign>0);
    }
    std::cout<<"Sky rotation: both slopes, detection, composite, denoise and trails passed\n";
}
