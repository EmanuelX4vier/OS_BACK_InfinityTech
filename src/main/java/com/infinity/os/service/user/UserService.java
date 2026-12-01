package com.infinity.os.service.user;

import com.infinity.os.dto.userdto.pass.UserAdminResetPassDTO;
import com.infinity.os.dto.userdto.pass.UserPassChangeDTO;
import com.infinity.os.dto.userdto.UserResponseDTO;
import com.infinity.os.dto.userdto.update.UserUpdateDTO;

public interface UserService {
    UserResponseDTO searchUser (Long id);
    UserResponseDTO updateUser (UserUpdateDTO dto);
    void deleteUser(Long id);
    void passChange (UserPassChangeDTO dto);
    void resetUserPass (Long id, UserAdminResetPassDTO dto);

}
