package com.infinity.os.service.user;

import com.infinity.os.dto.userdto.UserAdminResetPassDTO;
import com.infinity.os.dto.userdto.UserPassChangeDTO;
import com.infinity.os.dto.userdto.UserResponseDTO;
import com.infinity.os.dto.userdto.UserUpdateDTO;

public interface UserService {
    UserResponseDTO searchUser (Long id);
    UserResponseDTO updateUser (Long id, UserUpdateDTO dto);
    void deleteUser(Long id);
    void passChange (Long id, UserPassChangeDTO dto);
    void resetUserPass (Long id, UserAdminResetPassDTO dto);

}
