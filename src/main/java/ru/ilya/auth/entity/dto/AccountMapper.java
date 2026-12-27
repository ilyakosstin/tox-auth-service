package ru.ilya.auth.entity.dto;


import ru.coffeetox.toxutils.dto.auth.AccountPublicDto;
import ru.ilya.auth.entity.Account;

public abstract class AccountMapper {


    private static String avatarUrl(Account account) {
        return account.getAvatarVersion() == null ? null
                : "/api/account/" + account.getId() + "/avatar?v=" + account.getAvatarVersion();
    }

    public static AccountPublicDto toPublic(Account user) {
        return AccountPublicDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .profileName(user.getProfileName())
                .bio(user.getBio())
                .avatarUrl(avatarUrl(user))
                .createdAt(user.getCreatedAt())
                .build();
    }

    public static AccountPrivateDto toPrivate(Account user) {
        return AccountPrivateDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .profileName(user.getProfileName())
                .email(user.getEmail())
                .emailVerified(user.getEmailVerifiedAt() != null)
                .createdAt(user.getCreatedAt())
                .bio(user.getBio())
                .avatarUrl(avatarUrl(user))
                .build();
    }
}
