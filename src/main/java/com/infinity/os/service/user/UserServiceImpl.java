package com.infinity.os.service.user;

import com.infinity.os.dto.userdto.pass.UserAdminResetPassDTO;
import com.infinity.os.dto.userdto.pass.UserPassChangeDTO;
import com.infinity.os.dto.userdto.UserResponseDTO;
import com.infinity.os.dto.userdto.update.UserUpdateDTO;
import com.infinity.os.entity.User;
import com.infinity.os.exception.EmailAlreadyExistsException;
import com.infinity.os.exception.PassIncorrectException;
import com.infinity.os.exception.UserNotFoundException;
import com.infinity.os.mapper.UserMapper;
import com.infinity.os.repository.UserRepository;
import lombok.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.infinity.os.security.CustomUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder encoder;

    //Pega o usuário autenticado atual.
    private CustomUserDetails getAuthenticatedUser(){
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (CustomUserDetails) authentication.getPrincipal();
    }

    //CRUD
    //Create *Somente em AuthService*

    //Read
    public UserResponseDTO searchUser (Long id){

        //Procura no banco.
        User user = userRepository.findById(id).orElseThrow(UserNotFoundException::new);

        //Retorna
        return userMapper.toResponseDTO(user);
    }

    //Update
    public UserResponseDTO updateUser (UserUpdateDTO dto){

        User user = userRepository.findById(getAuthenticatedUser().getId()).orElseThrow(UserNotFoundException::new);

        // Só altera se o dado tiver sido enviado no JSON
        if (dto.getNome() != null) {
            user.setNome(dto.getNome());
        }

        if(dto.getEmail() != null){
            if(userRepository.existsByEmail(dto.getEmail().toLowerCase().trim())){
                throw new EmailAlreadyExistsException();
            }
            user.setEmail(dto.getEmail());
        }

        //Garante que o user foi atualizado.
        User updatedUser = userRepository.save(user);

        return userMapper.toResponseDTO(updatedUser);
    }

    public void passChange (UserPassChangeDTO dto){

        //TODO: Criar um exception específico para nova senha e repetir nova senha.
        User user = userRepository.findById(getAuthenticatedUser().getId()).orElseThrow(UserNotFoundException::new);

        if(encoder.matches(dto.getSenhaAtual(), user.getSenha())){
            if(dto.getNovaSenha().equals(dto.getRepetirNovaSenha())){
                user.setSenha(encoder.encode(dto.getNovaSenha()));
            }else{
                throw new PassIncorrectException();
            }
        }else{
            throw new PassIncorrectException();
        }

        User update = userRepository.save(user);
    }

    public void resetUserPass(Long id, UserAdminResetPassDTO dto) {

        //TODO: Criar um exception específico para nova senha e repetir nova senha.
        User user = userRepository.findById(id).orElseThrow(UserNotFoundException::new);

        if(dto.getNovaSenha().equals(dto.getRepetirNovaSenha())){
            user.setSenha(encoder.encode(dto.getNovaSenha()));
        }else{
            throw new PassIncorrectException();
        }

        User update = userRepository.save(user);

    }

    //Delete
    public void deleteUser(Long id) {

        //Verifica se o user existe.
        if (!userRepository.existsById(id)) {
            throw new UserNotFoundException();
        }
        userRepository.deleteById(id);
    }



}