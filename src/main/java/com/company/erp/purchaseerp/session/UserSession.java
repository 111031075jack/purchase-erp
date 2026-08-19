package com.company.erp.purchaseerp.session;

import com.company.erp.purchaseerp.model.User;

import java.util.Optional;


public class UserSession {

    private static User currentUser;

    private UserSession(){

    }

    public static void login(User user) {
        if(user == null){
            throw new IllegalArgumentException("登入使用者不可為null");
        }

        currentUser = user;

    }

    public static Optional<User> getCurrentUser(){
        return Optional.ofNullable(currentUser);
    }

    public static User requireCurrentUser(){
        return  getCurrentUser().orElseThrow(
                () -> new IllegalStateException("目前沒有登入使用者")
        );
    }

    public static boolean isLoggedIn(){
        return  currentUser != null;
    }

    public static boolean isAdmin(){
        return currentUser != null && currentUser.isAdmin();
    }

    public static void logout(){
        currentUser = null;
    }

}
