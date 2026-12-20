package com.daljoalab.pickshot.account.repository;

import java.util.Optional;

public interface UserRepository {

    Optional<UserDocument> findById(String uid);

    void save(UserDocument user);

    void updateStatus(String uid, String status);

    void delete(String uid);
}
