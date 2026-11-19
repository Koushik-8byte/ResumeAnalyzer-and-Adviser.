import java.util.*;
//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
//        int a;
//        int b;
//        int c;
//     System.out.println("Enter the value of a :");
//     a=sc.nextInt();
//        System.out.println("Enter the value of b :");
//        b=sc.nextInt();
//        System.out.println("Enter the value of c :");
//        c=sc.nextInt();
//        if(a>b && a>c )
//        {
//            System.out.println(a+" is greater than "+b+" is "+c);
//        }
//        if(b>c)
//            {
//            System.out.println(b+" is greater than "+c+" is "+a);
//            }
//        else
//            System.out.println(c + " is greater than " + a + " is " + b);
//        int max=a ;
//        if(b>max)
//        {
//            max=b;
//        }
//        if(c>max)
//        {
//            max=c;
//        }
//        System.out.println(max);
//        char ch=sc.next().trim().charAt(0);
//        if(ch >= 'a' && ch <= 'z' )
//        {
//            System.out.println("lowercase");
//        }
//        else System.out.println("uppercase");
        //        for(int i=2;i<=n;i++)
//        {
//             int fib=a+b;
//             a=b;
//             b=fib;
//        }
//int a=0;
//int b=1;
//        System.out.println("Enter the term to want :");
//        int n=sc .nextInt();
//        int count=2;
//
//        while(count<=n){
//            int temp=b;
//            b=b+a;
//            a=temp;
//            count++;
//        }
//        System.out.println("the series are  "+b);//      System.out.println("Enter the number you want:");
//        int n= sc.nextInt();
//        System.out.println("which number you choose to count ");
//        int option = sc.nextInt();
//        int count =0;
//        while(n>0)
//        {
//            if(n%10==option)
//            {
//                count++;
//            }
//            n=n/10;
//        }
//        System.out.println(count);
        System.out.println("Enter the number you want:");
        int n = sc.nextInt();

// Handle negative numbers
        if(n < 0) {
            n = Math.abs(n);  // Convert to positive
        }

        System.out.println("Which digit you want to count (0-9): ");
        int option = sc.nextInt();

// Validate option is a single digit
        if(option < 0 || option > 9) {
            System.out.println("❌ Error: Please enter a digit between 0-9!");
            return;  // or use sc.nextLine() to clear input and retry
        }

        int count = 0;
        int originalN = n;  // Store original for output

        while(n > 0) {
            if(n % 10 == option) {
                count++;
            }
            n = n / 10;
        }

// Handle if digit not found
        if(count == 0) {
            System.out.println("❌ Digit " + option + " not found in " + originalN);
        } else {
            System.out.println("✓ Digit " + option + " appears " + count + " times in " + originalN);
        }


        }
    }
