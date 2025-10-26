package edu.nu.owaspapivulnlab.mapper;

import edu.nu.owaspapivulnlab.dto.UserDTO;
import edu.nu.owaspapivulnlab.model.AppUser;

public class UserMapper {
    public static UserDTO toDTO(AppUser user) {
        if (user == null) {
            return null;
        }

        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setRole(user.getRole());
        dto.setIsAdmin(user.isAdmin());
        return dto;
    }
}