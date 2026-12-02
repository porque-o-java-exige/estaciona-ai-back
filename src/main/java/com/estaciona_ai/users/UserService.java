package com.estaciona_ai.users;

import com.estaciona_ai.email.EmailService;
import com.estaciona_ai.enums.RolesEnum;
import com.estaciona_ai.enums.StatusEnum;
import com.estaciona_ai.storage.StorageService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final StorageService storageService;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    private record OtpEntry(String code, LocalDateTime expiresAt) {}
    private final ConcurrentHashMap<String, OtpEntry> otpStorage = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();

    public UserService(
            UserRepository userRepository,
            UserMapper userMapper,
            StorageService storageService,
            PasswordEncoder passwordEncoder,
            EmailService emailService
    ) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.storageService = storageService;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    public UserResponse createUser(UserRequest userReq) {
        if (userReq == null) {
            throw new IllegalArgumentException("os dados inseridos estão inválidos");
        }
        if (userRepository.findByEmail(userReq.email()).isPresent()) {
            throw new DuplicateKeyException("já existe um usuário com esse email");
        }

        UserEntity newUser = userMapper.toEntity(userReq);
        newUser.setPassword(passwordEncoder.encode(userReq.password()));
        newUser.setCreatedAt(LocalDateTime.now());
        newUser.setRoles(RolesEnum.ROLE_USER);
        newUser.setStatus(StatusEnum.ACTIVE);

        userRepository.save(newUser);
        return userMapper.toResponse(newUser);
    }

    public List<UserResponse> getAllUsers() {
        List<UserEntity> users = userRepository.findAll();
        return userMapper.toResponseList(users);
    }

    public UserResponse getUserById(UUID id) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado com id: " + id));
        return userMapper.toResponse(user);
    }

    public UserResponse updateUser(UUID id, UserRequest userReq) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado com o id: " + id));

        userMapper.updateEntityFromDto(userReq, user);

        if (userReq.password() != null && !userReq.password().isBlank()) {
            user.setPassword(passwordEncoder.encode(userReq.password()));
        }

        user.setUpdatedAt(LocalDateTime.now());
        UserEntity updatedUser = userRepository.save(user);
        return userMapper.toResponse(updatedUser);
    }

    public void requestPasswordReset(UserForgotPasswordRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        userRepository.findByEmail(normalizedEmail).ifPresent(user -> {
            String code = String.format("%06d", secureRandom.nextInt(1_000_000));
            otpStorage.put(normalizedEmail, new OtpEntry(code, LocalDateTime.now().plusMinutes(10)));
            emailService.sendPasswordResetOtp(user.getEmail(), user.getName(), code);
        });
    }

    public void resetPassword(UserResetPasswordRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        OtpEntry entry = otpStorage.get(normalizedEmail);

        if (entry == null || LocalDateTime.now().isAfter(entry.expiresAt())) {
            otpStorage.remove(normalizedEmail);
            throw new IllegalArgumentException("Código inválido ou expirado. Solicite um novo código.");
        }

        if (!entry.code().equals(request.code().trim())) {
            throw new IllegalArgumentException("Código de verificação incorreto.");
        }

        UserEntity user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new EntityNotFoundException("Nenhum usuário encontrado com este e-mail."));

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        otpStorage.remove(normalizedEmail);
    }

    public UserResponse updateUserPhoto(UUID id, MultipartFile file) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado com o id: " + id));

        if (user.getPhotoUrl() != null && !user.getPhotoUrl().isBlank()) {
            storageService.delete(user.getPhotoUrl());
        }

        String newPhotoUrl = storageService.upload(file, "users");

        user.setPhotoUrl(newPhotoUrl);
        user.setUpdatedAt(LocalDateTime.now());

        UserEntity updatedUser = userRepository.save(user);
        return userMapper.toResponse(updatedUser);
    }

    public void deleteUserById(UUID id) {
        userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("não existe um usuário com esse id"));
        userRepository.deleteById(id);
    }
}