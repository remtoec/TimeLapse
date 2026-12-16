// Compare the exported transform against exact positions unrelated to fitted correspondences.
#include "../app/src/main/cpp/sky.hpp"
#include <iostream>
using namespace sky;
int main(){
    setNumThreads(2);
    Mat K=(Mat_<double>(3,3)<<3400,0,2592,0,3400,1944,0,0,1),rotation;
    Rodrigues(Vec3d(.008,.023,.018),rotation);
    Mat forward=K*rotation*K.inv();
    Stars truth,observed;
    for(int y=150;y<2550;y+=100)for(int x=200;x<4900;x+=100)truth.emplace_back(x,y);
    perspectiveTransform(truth,observed,forward);
    for(int scale:{4,2}){
        Mat ref(3888/scale,5184/scale,CV_8U),src(ref.size(),CV_8U);
        for(auto* p:{&ref,&src})if(!cin.read((char*)p->data,p->total()))return 2;
        auto a=stars(src,.72), b=stars(ref,.72);
        auto m=alignStars(a,b,src.size());
        if(m.H.empty())return 3;
        Mat up=(Mat_<double>(3,3)<<scale,0,0,0,scale,0,0,0,1);
        Stars estimated;
        perspectiveTransform(observed,estimated,up*m.H*up.inv());
        vector<double> errors;
        for(size_t i=0;i<truth.size();i++)errors.push_back(norm(estimated[i]-truth[i]));
        sort(errors.begin(),errors.end());
        auto median=errors[errors.size()/2];
        cout<<src.size()<<" stars="<<a.size()<<" inliers="<<m.inliers
            <<" fraction="<<m.fraction<<" overlap="<<m.overlap<<" fitted="<<m.error
            <<" grid="<<errors.size()<<" original median="<<median
            <<" p95="<<errors[errors.size()*95/100]<<endl;
        if(!isfinite(median) || median>=1)return 4;
    }
}
