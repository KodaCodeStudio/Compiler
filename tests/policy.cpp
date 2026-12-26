#include "../policy.h"
#include <cassert>
#include <iostream>
int main(){
    using namespace mid;
    assert(ceiling(8)==7 && ceiling(16)==15 && recommended(8)==3);
    assert(recommended(3)==2 && recommended(1)==0 && ceiling(0)==0);
    assert(ping({70,60,65},80)==65 && ping({70,-1,75},80)<0);
    assert(ping({20,55,30},80)<0 && ping({82,81,84},80)<0);
    assert(ping({80,81,79},80)==80);
    for(bool h:{true,false})for(int m=0;m<3;++m)assert(allowed(h,m)==(m==0));
    assert(name("MiD_Player")&&!name("--arg")&&!name("AB")&&!name("../../bad"));
    assert(latest({{"old","01",false,true},{"preview","04",true,true},{"arm","05",false,false},{"stable","03",false,true}})=="stable");
    assert(latest({{"preview","04",true,true}}).empty());
    for(int i=0;i<8;++i)assert(eligible(i&1,i&2,i&4)==(i==7));
    std::cout<<"Policy checks passed\n";
}
