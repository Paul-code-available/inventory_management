package service;

import static service.TestFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.paul.inventory_management.service.AppUserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.paul.inventory_management.dto.*;
import com.paul.inventory_management.entity.*;
import com.paul.inventory_management.enums.*;
import com.paul.inventory_management.exception.*;
import com.paul.inventory_management.mapper.*;
import com.paul.inventory_management.repository.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AppUserService")
class AppUserServiceTest {

    @Mock AppUserRepository appUserRepository;
    @Mock RoleRepository roleRepository;
    @Mock AppUserMapper appUserMapper;
    @InjectMocks AppUserService service;

    @Nested
    @DisplayName("create")
    class Create {

        final AppUserCreateDTO dto =
                new AppUserCreateDTO("Ana", "Ruiz", "ana@mail.com", null, "secret123", ID);

        @Test
        @DisplayName("guarda un usuario activo")
        void savesActiveUser() {
            Role role = role();
            AppUser user = user();
            user.setStatus(null);
            AppUserResponseDTO expected = userResponse();
            when(roleRepository.findById(ID)).thenReturn(Optional.of(role));
            when(appUserMapper.toEntity(dto, role)).thenReturn(user);
            when(appUserRepository.save(user)).thenReturn(user);
            when(appUserMapper.toDTO(user)).thenReturn(expected);

            assertThat(service.create(dto)).isSameAs(expected);
            assertThat(user.getStatus()).isEqualTo(Status.ACTIVE);
        }

        @Test
        @DisplayName("rechaza un email ya usado por un usuario activo")
        void rejectsDuplicatedEmail() {
            when(appUserRepository.existsByEmailAndStatus(dto.email(), Status.ACTIVE)).thenReturn(true);

            assertThatThrownBy(() -> service.create(dto))
                    .isInstanceOf(ResourceAlreadyExistsException.class);
            verify(appUserRepository, never()).save(any());
        }

        @Test
        @DisplayName("falla si el rol no existe")
        void failsWhenRoleDoesNotExist() {
            when(roleRepository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(dto))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Role not found with id " + ID);
            verify(appUserRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("consultas")
    class Find {

        @Test
        void findsById() {
            AppUser user = user();
            AppUserResponseDTO expected = userResponse();
            when(appUserRepository.findById(ID)).thenReturn(Optional.of(user));
            when(appUserMapper.toDTO(user)).thenReturn(expected);

            assertThat(service.findById(ID)).isSameAs(expected);
        }

        @Test
        void failsWhenIdDoesNotExist() {
            when(appUserRepository.findById(MISSING_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.findById(MISSING_ID))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        void findsByEmail() {
            AppUser user = user();
            AppUserResponseDTO expected = userResponse();
            when(appUserRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(user));
            when(appUserMapper.toDTO(user)).thenReturn(expected);

            assertThat(service.findByEmail("ana@mail.com")).isSameAs(expected);
        }

        @Test
        void failsWhenEmailDoesNotExist() {
            when(appUserRepository.findByEmail("no@mail.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.findByEmail("no@mail.com"))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("update")
    class Update {

        private AppUser existing() {
            AppUser user = user();
            when(appUserRepository.findById(ID)).thenReturn(Optional.of(user));
            return user;
        }

        private void expectSave(AppUser user) {
            when(appUserRepository.save(user)).thenReturn(user);
            when(appUserMapper.toDTO(user)).thenReturn(userResponse());
        }

        @Test
        @DisplayName("aplica todos los campos enviados")
        void updatesAllFields() {
            AppUser user = existing();
            Role newRole = Role.builder().id(2L).name("SELLER").build();
            when(roleRepository.findById(2L)).thenReturn(Optional.of(newRole));
            expectSave(user);

            service.update(ID, new AppUserUpdateDTO("Eva", "Lara", "eva@mail.com", "612", "newpass", 2L));

            assertThat(user)
                    .extracting(AppUser::getFirstName, AppUser::getLastName, AppUser::getEmail,
                            AppUser::getPhone, AppUser::getPassword, AppUser::getRole)
                    .containsExactly("Eva", "Lara", "eva@mail.com", "612", "newpass", newRole);
        }

        @ParameterizedTest(name = "valor [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = "   ")
        @DisplayName("conserva los datos cuando los campos vienen vacíos")
        void ignoresBlankFields(String blank) {
            AppUser user = existing();
            Role role = user.getRole();
            expectSave(user);

            service.update(ID, new AppUserUpdateDTO(blank, blank, blank, blank, blank, null));

            assertThat(user)
                    .extracting(AppUser::getFirstName, AppUser::getLastName, AppUser::getEmail,
                            AppUser::getPhone, AppUser::getPassword, AppUser::getRole)
                    .containsExactly("Ana", "Ruiz", "ana@mail.com", "6121111111", "secret123", role);
            verifyNoInteractions(roleRepository);
        }

        @Test
        void rejectsDuplicatedEmail() {
            existing();
            when(appUserRepository.existsByEmailAndIdNot("dup@mail.com", ID)).thenReturn(true);
            AppUserUpdateDTO dto = new AppUserUpdateDTO(null, null, "dup@mail.com", null, null, null);

            assertThatThrownBy(() -> service.update(ID, dto))
                    .isInstanceOf(ResourceAlreadyExistsException.class);
            verify(appUserRepository, never()).save(any());
        }

        @Test
        void rejectsDuplicatedPhone() {
            existing();
            when(appUserRepository.existsByPhoneAndIdNot("612", ID)).thenReturn(true);
            AppUserUpdateDTO dto = new AppUserUpdateDTO(null, null, null, "612", null, null);

            assertThatThrownBy(() -> service.update(ID, dto))
                    .isInstanceOf(ResourceAlreadyExistsException.class);
            verify(appUserRepository, never()).save(any());
        }

        @Test
        void failsWhenRoleDoesNotExist() {
            existing();
            when(roleRepository.findById(MISSING_ID)).thenReturn(Optional.empty());
            AppUserUpdateDTO dto = new AppUserUpdateDTO(null, null, null, null, null, MISSING_ID);

            assertThatThrownBy(() -> service.update(ID, dto))
                    .isInstanceOf(ResourceNotFoundException.class);
            verify(appUserRepository, never()).save(any());
        }

        @Test
        void rejectsInactiveUser() {
            existing().setStatus(Status.INACTIVE);
            AppUserUpdateDTO dto = new AppUserUpdateDTO("Eva", null, null, null, null, null);

            assertThatThrownBy(() -> service.update(ID, dto)).isInstanceOf(BusinessRuleException.class);
            verify(appUserRepository, never()).save(any());
        }

        @Test
        void failsWhenUserDoesNotExist() {
            when(appUserRepository.findById(MISSING_ID)).thenReturn(Optional.empty());
            AppUserUpdateDTO dto = new AppUserUpdateDTO(null, null, null, null, null, null);

            assertThatThrownBy(() -> service.update(MISSING_ID, dto))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        @DisplayName("hace borrado lógico")
        void marksUserAsInactive() {
            AppUser user = user();
            when(appUserRepository.findById(ID)).thenReturn(Optional.of(user));

            service.delete(ID);

            assertThat(user.getStatus()).isEqualTo(Status.INACTIVE);
            verify(appUserRepository).save(user);
            verify(appUserRepository, never()).delete(any());
        }

        @Test
        void failsWhenUserDoesNotExist() {
            when(appUserRepository.findById(MISSING_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(MISSING_ID))
                    .isInstanceOf(ResourceNotFoundException.class);
            verify(appUserRepository, never()).save(any());
        }
    }
}