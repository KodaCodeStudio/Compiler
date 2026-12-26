#pragma once
#include <algorithm>
#include <array>
#include <string>
#include <vector>
namespace mid {
    inline int ceiling(int total){return std::max(0,total-1);}
    inline int recommended(int total){return std::min(3,ceiling(total));}
    inline int ping(std::array<int,3> a,int limit){
        std::sort(a.begin(),a.end());
        return a[0]<0 || a[2]-a[0]>20 || a[1]>limit ? -1 : a[1];
    }
    inline bool name(const std::string& s){
        return s.size()>=3 && s.size()<=16 && s.find_first_not_of("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_")==s.npos;
    }
    inline bool allowed(bool horizon,int mode){
        // Only explicitly bound Microsoft identities can be passed to play.
        (void)horizon; return mode==0;
    }
    struct Build {std::string tag,date; bool preview,x64;};
    inline std::string latest(const std::vector<Build>& builds){
        std::string tag,date;
        for(auto& b:builds) if(b.x64&&!b.preview&&b.date>date){date=b.date;tag=b.tag;}
        return tag;
    }
    inline bool eligible(bool installed,bool completed,bool pinned){return installed&&completed&&pinned;}
}
