package com.taskflow.util;
import com.taskflow.exception.ValidationException;
public final class Validator {
    private Validator() {}
    public static String required(String value,String field,int max) {
        if(value==null||value.isBlank()) throw new ValidationException(field+" không được để trống.");
        if(value.strip().length()>max) throw new ValidationException(field+" tối đa "+max+" ký tự.");
        return value.strip();
    }
    public static void password(String p) { if(p==null||p.length()<8||p.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw new ValidationException("Mật khẩu cần ít nhất 8 ký tự và tối đa 72 byte UTF-8."); }
    public static void email(String email) { if(email==null||email.length()>150||!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw new ValidationException("Email không hợp lệ."); }
}
