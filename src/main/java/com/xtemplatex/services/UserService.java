package com.xtemplatex.services;

import com.xtemplatex.dto.UserDto;
import com.xtemplatex.models.User;
import com.xtemplatex.repositories.UserRepository;
import com.xtemplatex.util.EmailNormalizer;
import io.micrometer.common.util.StringUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<User> findByEmail(String email) {
        return repository.findByEmail(EmailNormalizer.normalize(email));
    }

    @Transactional
    public User save(User user) {
        user.setEmail(EmailNormalizer.normalize(user.getEmail()));
        processPassword(user);
        user = repository.save(user);
        return user;
    }

    @Transactional
    public User update(User foundUser, UserDto userDto) {
        User user = convertFromDto(userDto);
        processPassword(user);
        foundUser.setPassword(user.getPassword());
        repository.save(foundUser);
        return foundUser;
    }

    private void processPassword(User user) {
        if (StringUtils.isNotBlank(user.getPassword())) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        } else {
            user.setPassword(null);
        }
    }

    public User convertFromDto(UserDto userDto) {
        User user = new User();
        user.setEmail(EmailNormalizer.normalize(userDto.getEmail()));
        user.setPassword(userDto.getPassword());
        return user;
    }
}
