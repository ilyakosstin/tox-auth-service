package ru.ilya.auth.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "account_avatars")
@Getter
@NoArgsConstructor
public class AccountAvatar {
    @Id
    private UUID id;

    @MapsId
    @OneToOne(optional = false)
    @JoinColumn(name = "account_id")
    @org.hibernate.annotations.OnDelete(action = org.hibernate.annotations.OnDeleteAction.CASCADE)
    private Account account;

    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] data;

    @Column(nullable = false)
    private String contentType;

    public AccountAvatar(Account account, byte[] data, String contentType) {
        this.id = account.getId();
        this.account = account;
        replace(data, contentType);
    }

    public void replace(byte[] data, String contentType) {
        this.data = data;
        this.contentType = contentType;
    }
}
