package com.ryan.personal_website_backend.identity.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class AuthenticationService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final StudentDirectoryImpl studentDirectory;
    private final UserRepo userRepo;

    @Transactional
    public AuthenticationResponse registerStudent(RegisterRequest request) {
        ActivityNote.about(request.email().trim());
        Student student = studentDirectory.createStudentAccount(
                request.name(), request.email(), request.password(), Role.STUDENT);
        return new AuthenticationResponse(jwtService.generateToken(student.getUser()), Role.STUDENT);
    }

    @Transactional(readOnly = true)
    public AuthenticationResponse login(LoginRequest request) {
        ActivityNote.about(request.email().trim());
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim(), request.password()));
        User user = userRepo.findByEmailIgnoreCase(request.email().trim()).orElseThrow();
        return new AuthenticationResponse(jwtService.generateToken(user), user.role());
    }
}
