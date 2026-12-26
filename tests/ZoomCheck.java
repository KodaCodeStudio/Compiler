package mid;
class ZoomCheck {
    public static void main(String[] args) {
        Zoom z = new Zoom();
        if (z.next(90,true)!=45 || z.next(45,true)!=45 || z.next(45,false)!=90 || z.next(40,true)!=30)
            throw new AssertionError("zoom");
        System.out.println("Zoom state checks passed");
    }
}
