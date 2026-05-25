package Future.Jarvis.services;

import Future.Jarvis.dtos.LoginDto;
import Future.Jarvis.dtos.AuthResponseDto;
import Future.Jarvis.dtos.RegisterDto;
import Future.Jarvis.entities.Users;
import Future.Jarvis.exceptions.ResourceAlreadyExistsException;
import Future.Jarvis.exceptions.ResourceNotFoundException;
import Future.Jarvis.repositories.UserRepository;
import Future.Jarvis.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

   private final UserRepository userRepository;
   private final ModelMapper modelMapper;
   private final PasswordEncoder passwordEncoder;
   private final JwtTokenProvider jwtTokenProvider;
   private final AuthenticationManager authenticationManager;

   public RegisterDto createUser(RegisterDto registerDto) {
     Optional<Users> existingUser = userRepository.findByEmail(registerDto.getEmail());
    if(existingUser.isPresent()){
    throw  new ResourceAlreadyExistsException("User with email " + registerDto.getEmail() + " already exists");
       }
      var user = modelMapper.map(registerDto, Users.class);
      user.setPassword(passwordEncoder.encode(registerDto.getPassword()));
      var savedUser = userRepository.save(user);
      RegisterDto response = modelMapper.map(savedUser, RegisterDto.class);
      response.setPassword(null);
      return response;
   }

   public AuthResponseDto loginUser(LoginDto loginDto){
      Users users = userRepository.findByEmail(loginDto.getEmail()).orElseThrow(
               () -> new ResourceNotFoundException("User with email " + loginDto.getEmail() + " does not exist"));

      authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(loginDto.getEmail(), loginDto.getPassword()));
      String token = jwtTokenProvider.generateToken(users.getEmail());
      return new AuthResponseDto(token, "Bearer", jwtTokenProvider.expirationEpochMillis(), users.getEmail());
   }


}