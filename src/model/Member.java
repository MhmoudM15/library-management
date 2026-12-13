package model;

import java.time.LocalDate;

/**
 * A person who can sign in to the system. Borrowers, checkout clerks,
 * librarians and administrators are all Members; only the Role differs,
 * which is what the specification's actor diagram describes.
 */
public class Member {

    private final String memberId;
    private String name;
    private String password;
    private Role role;
    private String address;
    private String phone;
    private String email;
    private final LocalDate joinedOn;
    private double outstandingFines;

    public Member(String memberId, String name, String password, Role role,
                  String address, String phone, String email) {
        this.memberId = memberId;
        this.name = name;
        this.password = password;
        this.role = role;
        this.address = address;
        this.phone = phone;
        this.email = email;
        this.joinedOn = LocalDate.now();
        this.outstandingFines = 0.0;
    }

    public String getMemberId() {
        return memberId;
    }

    public String getName() {
        return name;
    }

    public String getPassword() {
        return password;
    }

    public Role getRole() {
        return role;
    }

    public String getAddress() {
        return address;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public LocalDate getJoinedOn() {
        return joinedOn;
    }

    public double getOutstandingFines() {
        return outstandingFines;
    }

    public boolean isStaff() {
        return role.atLeast(Role.CHECKOUT_CLERK);
    }

    public boolean mayManageCollection() {
        return role.atLeast(Role.LIBRARIAN);
    }

    public boolean mayManageStaff() {
        return role == Role.ADMINISTRATOR;
    }

    public boolean maySeeReports() {
        return role == Role.ADMINISTRATOR;
    }

    // --- used by the circulation desk -------------------------------------------

    public void chargeFine(double amount) {
        outstandingFines += amount;
    }

    public void creditFine(double amount) {
        outstandingFines -= amount;
        if (outstandingFines < 0.0) {
            outstandingFines = 0.0;
        }
    }

    // --- "Update a borrower's personal information" ------------------------------

    public void setName(String name) {
        this.name = name;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public String toString() {
        return memberId + " - " + name + " (" + role.label() + ")";
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Member)) {
            return false;
        }
        return memberId.equalsIgnoreCase(((Member) other).memberId);
    }

    @Override
    public int hashCode() {
        return memberId.toLowerCase().hashCode();
    }
}
