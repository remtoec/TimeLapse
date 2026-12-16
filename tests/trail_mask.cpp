// Compare the camera-space track filter against a clean control, using the
// same star positions and brightness in all three accumulation paths.
#include "../app/src/main/cpp/sky.hpp"
#include <iostream>
using namespace sky;

int main(){
    setNumThreads(2);
    Mat base(972,1296,CV_8UC4,Scalar(12,19,30,255));
    RNG rng(218);vector<Point> stars;
    for(int i=0;i<500;i++)stars.emplace_back(rng.uniform(20,1200),rng.uniform(10,630));
    // An intentional star crossing at the exact centre of the marked line.
    stars.emplace_back(622,400);
    for(double decay:{1.,.93}){
        Mat clean=base.clone(),raw=base.clone(),masked=base.clone();
        for(int i=0;i<24;i++){
            Mat photo=base.clone();
            for(auto p:stars)circle(photo,p+Point(i*2,i/3),1,Scalar(120,175,210,255),-1);
            trail(clean,base,photo,.75,decay,5,1,0);
            vector<double> strokes;
            if(i>=10 && i<=14){
                int x=646+(i-12)*110;
                line(photo,{x,120},{x,690},Scalar(250,240,244,255),2);
                strokes={double(x),120,double(x),690,4};
            }
            trail(raw,base,photo,.75,decay,5,1,0);
            trail(masked,base,photo,.75,decay,5,1,0,0,strokes);
        }
        int extraRaw=0,extraMasked=0,lost=0,lit=0;
        for(int y=0;y<base.rows;y++)for(int x=0;x<base.cols;x++){
            int ref=clean.at<Vec4b>(y,x)[0],v=masked.at<Vec4b>(y,x)[0];
            lit+=ref>12;
            extraRaw+=raw.at<Vec4b>(y,x)[0]>ref;
            extraMasked+=v>ref;
            lost+=v<ref;
        }
        cout<<"decay="<<decay<<" raw brighter="<<extraRaw<<" masked brighter="<<extraMasked
            <<" dimmer="<<lost<<" control lit="<<lit<<" loss%="<<100.*lost/lit<<endl;
        if(extraRaw<1000 || extraMasked!=0 || lost==0 || 100*lost>=lit)return 1;
    }
}
