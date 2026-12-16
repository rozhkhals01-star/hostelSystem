package com.rbma.hostel.service;

import com.rbma.hostel.domain.Manager;
import com.rbma.hostel.domain.Receptionist;
import com.rbma.hostel.domain.Staff;
import com.rbma.hostel.repository.StaffRepository;
import com.rbma.hostel.security.PasswordHasher;
import java.util.Optional;
import java.util.logging.Logger;

/** Login and staff accounts (UC-01, UC-02; US-07, US-08; NFR-07). */
public class AuthService {

    private static final Logger LOG = Logger.getLogger(AuthService.class.getName());

    private final StaffRepository staffRepo;
    private final PasswordHasher hasher;

    public AuthService(StaffRepository staffRepo, PasswordHasher hasher) {
        this.staffRepo = staffRepo;
        this.hasher = hasher;
    }

    /** US-07: returns the staff member if the username and password are right and the account is active. */
    public Optional<Staff> login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            return Optional.empty();
        }
        Optional<Staff> staff = staffRepo.findByUsername(username.trim());
        if (staff.isEmpty() || !staff.get().isActive()
                || !hasher.matches(password, staff.get().getPasswordHash())) {
            return Optional.empty();
        }
        return staff;
    }

    /** On the very first start, creates one manager and one receptionist so the team can log in. */
    public void createDefaultAccountsIfEmpty() {
        if (staffRepo.count() > 0) {
            return;
        }
        Manager manager = new Manager();
        manager.setFullName("Default Manager");
        manager.setUsername("manager");
        manager.setPasswordHash(hasher.hash("manager123"));
        staffRepo.insert(manager);

        Receptionist receptionist = new Receptionist();
        receptionist.setFullName("Default Receptionist");
        receptionist.setUsername("reception");
        receptionist.setPasswordHash(hasher.hash("reception123"));
        receptionist.setShift("Day");
        staffRepo.insert(receptionist);

        LOG.warning("Created default accounts manager/manager123 and reception/reception123. "
                + "Change them before real use.");
    }
}
