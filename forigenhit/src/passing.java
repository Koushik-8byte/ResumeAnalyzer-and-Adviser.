import java.util.*;
import java.util.Vector;

public class passing {
    public static void main(String[] args) {
//       String  name="koushik";
//       change(name);
//        System.out.println(name);
//        int a=10;
//        int b=20;
//        System.out.println("the value of 'a' when it initialized is "+a);
//        System.out.println("the value of 'b'  when it iniatilized is "+b);
//        swap(a,b);
//        System.out.println("the values of  a and b are "+a+" "+b);
//        int[] arr={1,2,3,45,6};
//        change(arr);
//        System.out.println(Arrays.toString(arr));
        Vector<String> v=new Vector<>();
        v.add("k");
        v.add("o");
        v.add("w");
        v.add("s");
        v.add("h");
        v.add("i");
        v.add("k");
        Enumeration<String> e = v.elements();
        while(e.hasMoreElements()){
            System.out.println(e.nextElement() );
        }
    }
//
//    private static void swap(int a, int b)
//    {
//        System.out.println("the value of 'a' before swapping is "+a);
//        System.out.println("the value of 'b' before swaping  is  "+b);
//        int temp=a;
//        a=b;
//        b=temp;
//        System.out.println("the value of 'a' after swapping is "+a);
//        System.out.println("the value of 'b' after swapping  is  "+b);
//
////        System.out.println(a+" "+b);
//    }

//    public static void  change(String naam){
//        naam="loveday";
//    }
//    public static void change(int[] nums){
//         nums[0]=99;
//    }
}
