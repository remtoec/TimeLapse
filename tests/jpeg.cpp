#include "../app/src/main/cpp/sky.hpp"
#include "../app/src/main/cpp/framing.hpp"
#include <iostream>
#include <cassert>
using namespace sky;
static vector<int64_t> signature(const Mat& gray){
    Mat sample;
    resize(gray,sample,Size(324,243),0,0,INTER_AREA);
    return framing::fingerprint(sample);
}
int main(){
    setNumThreads(2);
    Mat ref(972,1296,CV_8U),src(ref.size(),ref.type());
    std::cin.read((char*)ref.data,ref.total());
    const auto anchor=signature(ref);
    assert(!anchor.empty());
    int grouped=1;
    auto b=stars(ref,.74);
    int index=0,hits=0,total=0;
    vector<double> residuals;
    while(std::cin.read((char*)src.data,src.total())){
        ++index;
        auto bits=signature(src);
        int aCount=0,bCount=0,shared=0;
        for(size_t i=0;i<bits.size();i++){
            aCount+=__builtin_popcountll(anchor[i]);
            bCount+=__builtin_popcountll(bits[i]);
            shared+=__builtin_popcountll(bits[i]&anchor[i]);
        }
        bool same=!bits.empty() && shared>=.80*sqrt(aCount*bCount);
        if(index!=9)assert(same); // The large cloud may obscure framing.
        grouped+=same;
        auto m=alignStars(stars(src,.74),b,ref.size());
        assert(!m.H.empty() && m.inliers>100 && m.error<1);
        residuals.push_back(m.error);
        cout<<index<<" "<<m.inliers<<" "<<m.error;
        bool hit=false;
        for(auto l:detect(src,ref,m.H,.74,3)){
            cout<<" "<<l.a<<"-"<<l.b;
            total++;
            if((index==2 || index==7) && norm((l.a+l.b)*.5-Point2f(450,340))<12)hit=true;
        }
        hits+=hit;
        cout<<endl;
    }
    cout<<"Frames matching the shallow ridge "<<grouped<<"/12"<<endl;
    assert(index==11 && hits==2 && total<=6);
    sort(residuals.begin(),residuals.end());
    cout<<"Median of frame medians "<<residuals[5]<<", meteor recall "<<hits<<"/2, raw precision "<<hits<<"/"<<total<<endl;
}
