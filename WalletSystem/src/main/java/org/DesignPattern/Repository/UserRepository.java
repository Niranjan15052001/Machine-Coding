package org.DesignPattern.Repository;

import org.DesignPattern.entities.User;

import java.util.HashMap;
import java.util.Map;

public class UserRepository {
    private Map<String, User> userMap = new HashMap<>();


    private static final UserRepository userRepository = new UserRepository();
    private UserRepository(){}

    public static UserRepository getUserRepository(){
        return userRepository;
    }
    public void save(User user){
        if(userMap.containsKey(user.getId())){
            throw new RuntimeException("user already exists");
        }
        userMap.putIfAbsent(user.getId(), user);
    }

    public User getUserById(String id){
        User user = userMap.get(id);
        return user;
    }
}
