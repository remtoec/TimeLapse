#include "../app/src/main/cpp/sky.hpp"
#include <iostream>
using namespace sky;
int main(){
    setNumThreads(2);
    Mat ref(972,1296,CV_8U),src(ref.size(),ref.type());
    std::cin.read((char*)ref.data,ref.total());
    auto b=stars(ref,.74);
    int index=0;
    while(std::cin.read((char*)src.data,src.total())){
        auto m=alignStars(stars(src,.74),b,ref.size());
        std::cout<<++index<<" "<<m.inliers<<" "<<m.error;
        if(!m.H.empty())for(auto l:detect(src,ref,m.H,.74,3))std::cout<<" "<<l.a<<"-"<<l.b;
        std::cout<<std::endl;
    }
}
