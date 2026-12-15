#pragma once
#include <opencv2/imgproc.hpp>
#include <vector>
#include <algorithm>
#include <cmath>

namespace framing {
// Encode the strongest signed edges in the lower two thirds. Use four
// overlapping direction planes so a small angle change doesn't flip a bin.
inline std::vector<int64_t> fingerprint(const cv::Mat& gray) {
    using namespace cv;
    if(gray.cols<48 || gray.rows<48)return {};
    Mat clean,small,x,y;
    medianBlur(gray,clean,3);
    resize(clean,small,Size(48,48),0,0,INTER_AREA);
    small.convertTo(small,CV_32F);
    GaussianBlur(small,small,Size(5,5),.85);
    Sobel(small,x,CV_32F,1,0,3,1./8);
    Sobel(small,y,CV_32F,0,1,3,1./8);
    constexpr int cells=48*32,words=cells/64;
    std::vector<float> strength;
    strength.reserve(cells);
    for(int j=16;j<48;j++)for(int i=0;i<48;i++)
        strength.push_back(std::hypot(x.at<float>(j,i),y.at<float>(j,i)));
    std::nth_element(strength.begin(),strength.begin()+cells/9,strength.end(),std::greater<float>());
    float cutoff=std::max(1.25f,strength[cells/9]);
    std::vector<int64_t> bits(4*words);
    int edges=0,columns=0,horizontal=0;
    float mass[6]={},height[6]={};
    for(int k=0;k<cells;k++){
        int i=k%48,j=16+k/48;
        float dx=x.at<float>(j,i),dy=y.at<float>(j,i);
        float mag=std::hypot(dx,dy);
        if(mag<cutoff)continue;
        columns|=1<<(i/8);
        mass[i/8]+=mag;
        height[i/8]+=mag*j;
        ++edges;
        if(std::abs(dx)>.38f*mag)++horizontal;
        float planes[]={dx,-dx,dy,-dy};
        for(int p=0;p<4;p++)if(planes[p]>.38f*mag)
            bits[p*words+k/64]|=uint64_t(1)<<(k%64);
    }
    // Dark sky, isolated lights and a featureless horizontal band are ambiguous.
    if(edges<56 || __builtin_popcount(columns)<3)return {};
    if(horizontal<12){
        // Gently sloping ridges can have only near-vertical gradients. Look
        // for a change in edge height across well-supported image strips.
        float top=48,bottom=0;
        int supported=0;
        for(int i=0;i<6;i++)if(mass[i]>=8*cutoff){
            top=std::min(top,height[i]/mass[i]);
            bottom=std::max(bottom,height[i]/mass[i]);
            ++supported;
        }
        if(supported<3 || bottom-top<1.2f)return {};
    }
    return bits;
}
}
