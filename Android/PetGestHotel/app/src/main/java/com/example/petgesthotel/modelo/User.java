package com.example.petgesthotel.modelo;

import org.json.JSONObject;

import java.util.Date;

public class User {
    public static int autoincrementId = 1;
    private int id;
    private String username,email,password;

    private UserProfile profile;
    /** Endereço da fotografia de perfil (precisa do token), ou null se não tiver. */
    private String avatarUrl;

    public User(int id, String username, String email, String password) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
    }

    /** Resposta de GET/PUT api/auth/me: os dados da conta e o perfil vêm no mesmo objeto. */
    public static User fromJson(JSONObject json) {
        User user = new User(json.optInt("id"), Json.texto(json, "username"),
                Json.texto(json, "email"), null);
        user.setProfile(UserProfile.fromJson(json));
        user.avatarUrl = Json.texto(json, "avatar_url");
        return user;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public UserProfile getProfile() {
        return profile;
    }

    public void setProfile(UserProfile profile) {
        this.profile = profile;
    }
}
