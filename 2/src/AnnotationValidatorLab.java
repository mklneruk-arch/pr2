import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;


public class AnnotationValidatorLab {

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    public @interface IntRange {
        int min() default 0;                 
        int max() default Integer.MAX_VALUE;  
        String message() default "Value is out of range";
    }

  
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    public @interface RegexValidation {
        String pattern() default ".*";       
        String message() default "Invalid format";
    }


    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    public @interface Required {
        String message() default "Field is mandatory";
    }



    static class User {
        @Required
        @RegexValidation(pattern = "^[A-Z][a-z]+$", message = "Name must start with Capital letter")
        private String name;

        @IntRange(min = 18, max = 120, message = "Age must be between 18 and 120")
        private int age;

        @Required
        @RegexValidation(pattern = "^[\\w-\\.]+@([\\w-]+\\.)+[\\w-]{2,4}$", message = "Invalid email format")
        private String email;

        public User(String name, int age, String email) {
            this.name = name;
            this.age = age;
            this.email = email;
        }
    }

    static class Product {
        @Required
        private String title;

        @IntRange(min = 1, max = 10000, message = "Price must be positive and under 10000")
        private int price;

        @RegexValidation(pattern = "^SKU-\\d{4}$", message = "Code format must be SKU-XXXX")
        private String skuCode;

        public Product(String title, int price, String skuCode) {
            this.title = title;
            this.price = price;
            this.skuCode = skuCode;
        }
    }



    static class ObjectValidator {

    
         
        public static List<String> validate(Object object) {
            List<String> errors = new ArrayList<>();
            Class<?> clazz = object.getClass();
            

            for (Field field : clazz.getDeclaredFields()) {
                field.setAccessible(true); 

                try {
                    Object value = field.get(object);

                   
                    if (field.isAnnotationPresent(Required.class)) {
                        if (value == null || (value instanceof String && ((String) value).isEmpty())) {
                            Required annotation = field.getAnnotation(Required.class);
                            errors.add(formatError(clazz, field, annotation.message(), "null/empty"));
                            continue; 
                        }
                    }

                  
                    if (field.isAnnotationPresent(IntRange.class)) {
                        if (value instanceof Integer) {
                            int intValue = (Integer) value;
                            IntRange annotation = field.getAnnotation(IntRange.class);
                            if (intValue < annotation.min() || intValue > annotation.max()) {
                                String msg = annotation.message() + String.format(" [%d..%d]", annotation.min(), annotation.max());
                                errors.add(formatError(clazz, field, msg, value));
                            }
                        }
                    }

                 
                    if (field.isAnnotationPresent(RegexValidation.class) && value != null) {
                        if (value instanceof String) {
                            String strValue = (String) value;
                            RegexValidation annotation = field.getAnnotation(RegexValidation.class);
                            if (!Pattern.matches(annotation.pattern(), strValue)) {
                                errors.add(formatError(clazz, field, annotation.message(), value));
                            }
                        }
                    }

                } catch (IllegalAccessException e) {
                    e.printStackTrace();
                }
            }
            return errors;
        }

        private static String formatError(Class<?> clazz, Field field, String msg, Object value) {
            return String.format("FAILED [%s.%s]: Value '%s' -> %s", 
                    clazz.getSimpleName(), field.getName(), value, msg);
        }
    }



    public static void main(String[] args) {
        System.out.println("=== 1. Валідація користувачів ===");
        
     
        User validUser = new User("Alex", 25, "alex@example.com");
        printReport(validUser);

  
        User invalidUser = new User("bob", 15, "bob-mail.com");
        printReport(invalidUser);

        System.out.println("\n=== 2. Валідація товарів ===");


        Product validProduct = new Product("Laptop", 1500, "SKU-1234");
        printReport(validProduct);

 
        Product invalidProduct = new Product(null, 0, "INVALID-CODE");
        printReport(invalidProduct);
        
        System.out.println("\n=== 3. Висновки ===");
        printConclusions();
    }

    private static void printReport(Object obj) {
        System.out.println("Checking object: " + obj.getClass().getSimpleName());
        List<String> errors = ObjectValidator.validate(obj);

        if (errors.isEmpty()) {
            System.out.println(" -> OK (Valid)");
        } else {
            System.out.println(" -> VIOLATIONS FOUND:");
            errors.forEach(e -> System.out.println("    * " + e));
        }
        System.out.println("------------------------------------------------");
    }

    private static void printConclusions() {
        System.out.println("""
            1. Використання анотацій (Annotations) дозволяє відокремити метадані про правила валідації 
               від бізнес-логіки. Це робить код моделей чистішим (декларативний стиль).
               
            2. Рефлексія (Reflection API) дає змогу писати універсальні валідатори, які працюють 
               з будь-якими класами, не знаючи їх структури на етапі компіляції.
               
            3. Параметри RetentionPolicy.RUNTIME критично важливі. Без них JVM відкинула б анотації 
               після компіляції, і рефлексія не змогла б їх прочитати під час виконання програми.
               
            4. Недоліки підходу: Рефлексія працює повільніше за прямі виклики методів, а помилки 
               в іменах полів або типах даних можуть виникнути лише в Runtime.
            """);
    }
}