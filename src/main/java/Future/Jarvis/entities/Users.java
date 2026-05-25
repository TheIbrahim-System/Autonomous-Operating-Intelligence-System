package Future.Jarvis.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;
import java.util.Arrays;
import java.util.stream.Collectors;

@Entity
@Table(name = "users")
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class Users {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    @NotBlank(message = "Name is required")
    private String name;
    @Column(nullable = false, unique = true)
    @NotBlank(message = "Email is required")
    private String email;
    @NotBlank(message = "Password is required")
    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    @Builder.Default
    private String roles = "USER"; // Default role as a comma-separated string

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Tasks> tasks;

    // Helper methods to get/set roles as a List<String>
    public List<String> getRoleList() {
        return Arrays.stream(this.roles.split(","))
                .map(String::trim)
                .collect(Collectors.toList());
    }

    public void setRoleList(List<String> roleList) {
        this.roles = String.join(",", roleList);
    }
}
