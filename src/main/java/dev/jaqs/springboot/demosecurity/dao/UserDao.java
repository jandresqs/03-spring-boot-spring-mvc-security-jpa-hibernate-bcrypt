package dev.jaqs.springboot.demosecurity.dao;

import dev.jaqs.springboot.demosecurity.entity.User;

public interface UserDao {

    User findByUserName(String userName);
    
}
