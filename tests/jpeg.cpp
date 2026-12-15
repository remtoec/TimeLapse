#include "../app/src/main/cpp/sky.hpp"
#include <iostream>
#include <cassert>
using namespace sky;
int main(){
    setNumThreads(2);
    Mat ref(972,1296,CV_8U),src(ref.size(),ref.type());
    std::cin.read((char*)ref.data,ref.total());
    auto b=stars(ref,.74);
    int index=0,hits=0,total=0;
    vector<double> residuals;
    while(std::cin.read((char*)src.data,src.total())){
        ++index;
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
    assert(index==11 && hits==2);
    sort(residuals.begin(),residuals.end());
    cout<<"Median of frame medians "<<residuals[5]<<", meteor recall "<<hits<<"/2, raw precision "<<hits<<"/"<<total<<endl;
}
