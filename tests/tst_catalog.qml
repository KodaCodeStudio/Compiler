import QtQuick
import QtTest
import "../Logic.js" as Logic
TestCase {
    name: "Catalog"
    function test_stableOnly(){
        compare(Logic.filter([{type:"preview",date:"2"},{type:"stable",date:"1"}],true,false)[0].date,"1")
    }
    function test_empty() {compare(Logic.filter([],false,false).length,0)}
}
