import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Classes follow Part 4 (class diagram) of the project documentation.

class User implements java.io.Serializable {
    private final int userId;
    private String name;
    private String email;
    private String password;
    private boolean loggedIn;

    public User(int userId, String name, String email, String password) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    public boolean login(String email, String password) {
        loggedIn = this.email.equalsIgnoreCase(email) && this.password.equals(password);
        return loggedIn;
    }

    public void logout() { loggedIn = false; }

    public void updateProfile(String name, String email, String password) {
        Check.filled(name, email, password);
        this.name = name;
        this.email = email;
        this.password = password;
    }

    public int getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public boolean isLoggedIn() { return loggedIn; }
}

class Check {
    static void filled(String... values) {
        for (String v : values) {
            if (v == null || v.trim().isEmpty()) throw new IllegalArgumentException("Incomplete information.");
        }
    }

    static void that(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }
}

class Admin extends User {
    private final String adminCode;

    public Admin(int id, String name, String email, String password, String adminCode) {
        super(id, name, email, password);
        this.adminCode = adminCode;
    }

    public String getAdminCode() { return adminCode; }

    // Renewal needs admin approval and a payment that was not yet used
    public void manageMembership(Customer customer) {
        Check.that(customer.isActive(), "This member is inactive.");
        Membership membership = customer.getMembership();
        Payment payment = membership.unusedPayment();
        Check.that(payment != null, "No new payment. The cashier must process a payment first.");
        membership.renew();
        payment.markApplied();
    }

    public void assignTrainer(Customer customer, Trainer trainer) {
        Check.that(customer.isActive(), "This member is inactive.");
        if (customer.getTrainer() != null) customer.getTrainer().getCustomers().remove(customer);
        customer.setTrainer(trainer);
        trainer.getCustomers().add(customer);
    }

    public void deactivateMember(Customer customer) {
        customer.setMemberStatus("Inactive");
        for (Membership m : customer.getMemberships()) m.deactivate();
    }

    public void activateMember(Customer customer) {
        customer.setMemberStatus("Active");
        for (Membership m : customer.getMemberships()) m.activate();
    }

    // A customer can have 0..* memberships (Part 4.3); the newest one is the current one
    public void addMembership(Customer customer, int membershipId, String planType) {
        Check.that(customer.isActive(), "This member is inactive.");
        customer.addMembership(membershipId, planType);
    }

    // Admin manages the membership plans (Part 2.1): add a plan or change its length and fee
    public void managePlan(String name, int months, double fee) {
        Check.filled(name);
        Check.that(months > 0, "Months must be more than zero.");
        Check.that(fee > 0, "Fee must be more than zero.");
        Membership.setPlan(name, months, fee);
    }

    public GuestPass manageGuestPass(int passId, Customer customer, String guest, LocalDate visit) {
        Check.that(customer.isActive(), "This member is inactive.");
        GuestPass pass = new GuestPass(passId, guest, visit);
        pass.issuePass();
        customer.getMembership().getGuestPasses().add(pass);
        return pass;
    }
}

class Cashier extends User {
    private final String cashierCode;
    private final List<Payment> payments = new ArrayList<>();

    public Cashier(int id, String name, String email, String password, String cashierCode) {
        super(id, name, email, password);
        this.cashierCode = cashierCode;
    }

    public String getCashierCode() { return cashierCode; }

    public boolean applyVoucher(Payment payment, Voucher voucher) {
        if (voucher == null || !voucher.validate()) return false;
        payment.setVoucher(voucher);
        return true;
    }

    public Payment processPayment(int paymentId, Customer customer, double amount, Voucher voucher) {
        Check.that(customer.isActive(), "This member is inactive.");
        Payment payment = new Payment(paymentId, customer.getName(), amount);
        if (voucher != null) Check.that(applyVoucher(payment, voucher), "Voucher is used or expired.");
        payment.recordPayment();
        customer.getMembership().getPayments().add(payment);
        payments.add(payment);
        return payment;
    }

    public String issueReceipt(Payment payment) { return payment.generateReceipt() + "\nCashier: " + getName(); }
    public List<Payment> viewPaymentHistory() { return payments; }
}

class Customer extends User {
    private String contactNumber;
    private String memberStatus = "Active";
    private final List<Membership> memberships = new ArrayList<>();
    private Trainer trainer;
    private final List<FitnessGoal> goals = new ArrayList<>();
    private final List<TrainerAppointment> appointments = new ArrayList<>();
    private final List<EquipmentReservation> reservations = new ArrayList<>();
    private final List<String> checkIns = new ArrayList<>();

    public Customer(int id, String name, String email, String password, String contactNumber) {
        super(id, name, email, password);
        this.contactNumber = contactNumber;
    }

    public void registerAccount(int membershipId, String planType) {
        Check.filled(getName(), getEmail(), getPassword(), contactNumber, planType);
        memberships.add(new Membership(membershipId, planType));
    }

    public void addMembership(int membershipId, String planType) {
        Check.filled(planType);
        memberships.add(new Membership(membershipId, planType));
    }

    public String viewMembership() {
        Membership membership = getMembership();
        return "Name: " + getName() + "\nEmail: " + getEmail() + "\nContact: " + contactNumber
                + "\nMember status: " + memberStatus + "\nMemberships: " + memberships.size()
                + "\nCurrent plan: " + membership.getPlanType()
                + "\nValid: " + membership.getStartDate() + " to " + membership.getEndDate()
                + "\nTrainer: " + (trainer == null ? "None" : trainer.getName())
                + "\nCheck-ins: " + checkIns.size()
                + "\nPayments: " + (membership.getPayments().isEmpty() ? "None" : "")
                + membership.getPayments().stream().map(p -> "\n   #" + p.getPaymentId() + " " + p.getPaymentDate()
                        + " - PHP " + p.getAmount() + " (" + p.getStatus() + ")").collect(java.util.stream.Collectors.joining());
    }

    public void bookAppointment(TrainerAppointment appointment) {
        Check.that(isActive(), "This member is inactive.");
        Check.that(trainer != null, "No trainer assigned yet. Ask the admin.");
        appointment.book();
        appointments.add(appointment);
        trainer.getAppointments().add(appointment);
    }

    public void reserveEquipment(EquipmentReservation reservation) {
        Check.that(isActive(), "This member is inactive.");
        reservation.reserve();
        reservations.add(reservation);
    }

    public String checkProgress() {
        StringBuilder text = new StringBuilder();
        for (FitnessGoal goal : goals) {
            text.append(goal.getDescription()).append(" (").append(goal.getStatus()).append(")\n");
            for (WorkoutProgress p : goal.getProgress()) text.append("   ").append(p.viewProgress()).append('\n');
        }
        return text.length() == 0 ? "No fitness goals yet." : text.toString();
    }

    public void checkIn() {
        Check.that(isActive(), "Inactive members cannot check in.");
        Check.that(!getMembership().isExpired(), "Membership has expired.");
        checkIns.add(LocalDate.now().toString());   
    }

    public boolean isActive() { return memberStatus.equals("Active"); }
    public String getMemberStatus() { return memberStatus; }
    public void setMemberStatus(String status) { memberStatus = status; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    public Membership getMembership() { return memberships.get(memberships.size() - 1); }
    public List<Membership> getMemberships() { return memberships; }
    public Trainer getTrainer() { return trainer; }
    public void setTrainer(Trainer trainer) { this.trainer = trainer; }
    public List<FitnessGoal> getGoals() { return goals; }
    public List<TrainerAppointment> getAppointments() { return appointments; }
    public List<EquipmentReservation> getReservations() { return reservations; }
}

class Trainer extends User {
    private final String specialization;
    private final List<Customer> customers = new ArrayList<>();
    private final List<TrainerAppointment> appointments = new ArrayList<>();

    public Trainer(int id, String name, String email, String password, String specialization) {
        super(id, name, email, password);
        this.specialization = specialization;
    }

    public void createFitnessGoal(Customer customer, int goalId, String description, LocalDate target) {
        Check.that(customer.isActive(), "This member is inactive.");
        Check.that(customer.getTrainer() == this, "This customer is not assigned to you.");
        FitnessGoal goal = new FitnessGoal(goalId);
        goal.createGoal(description, target);
        goal.setTrainer(this);
        customer.getGoals().add(goal);
    }

    public void updateFitnessGoal(FitnessGoal goal, String description, LocalDate target) {
        goal.updateGoal(description, target);
    }

    public List<Customer> viewAssignedCustomers() { return customers; }

    // Completing a goal earns a reward (Part 1 scope)
    public void evaluateProgress(Customer customer, FitnessGoal goal, boolean freeMonth) {
        Check.that(!goal.getStatus().equals("Completed"), "This goal is already completed.");
        Check.that(!goal.getProgress().isEmpty(), "Record some workout progress first.");
        goal.markCompleted();
        if (freeMonth) {
            customer.getMembership().addFreeMonth();
            goal.setReward("1 free month");
        } else {
            goal.setReward("Free protein shake");
        }
    }

    public String getSpecialization() { return specialization; }
    public List<Customer> getCustomers() { return customers; }
    public List<TrainerAppointment> getAppointments() { return appointments; }
}

class Membership implements java.io.Serializable {
    private final int membershipId;
    private final String planType;
    private final LocalDate startDate = LocalDate.now();
    private LocalDate endDate;
    private String status = "Active";
    private final List<Payment> payments = new ArrayList<>();
    private final List<GuestPass> guestPasses = new ArrayList<>();

    public Membership(int membershipId, String planType) {
        this.membershipId = membershipId;
        this.planType = planType;
        this.endDate = computeExpiry();
    }

    // Membership plans (name -> months / fee). The admin can add or change them.
    static final java.util.Map<String, Integer> PLAN_MONTHS = new java.util.LinkedHashMap<>();
    static final java.util.Map<String, Double> PLAN_FEES = new java.util.LinkedHashMap<>();
    static {
        setPlan("Monthly", 1, 500);
        setPlan("Quarterly", 3, 1400);
        setPlan("Annual", 12, 5000);
    }

    static String findPlan(String name) {
        for (String p : PLAN_FEES.keySet()) if (p.equalsIgnoreCase(name.trim())) return p;
        return null;
    }

    static void setPlan(String name, int months, double fee) {
        String key = name.trim().isEmpty() ? name : findPlan(name);
        if (key == null) key = name.trim();
        PLAN_MONTHS.put(key, months);
        PLAN_FEES.put(key, fee);
    }

    private int months() { return PLAN_MONTHS.getOrDefault(planType, 1); }
    public double getFee() { return PLAN_FEES.getOrDefault(planType, 0.0); }

    // New end date counted from the current end date, or from today if already expired
    public LocalDate computeExpiry() {
        if (endDate == null) return startDate.plusMonths(months());
        LocalDate from = isExpired() ? LocalDate.now() : endDate;
        return from.plusMonths(months());
    }

    public void renew() { endDate = computeExpiry(); }
    public void addFreeMonth() { endDate = (isExpired() ? LocalDate.now() : endDate).plusMonths(1); }
    public void activate() { status = "Active"; }
    public void deactivate() { status = "Inactive"; }
    public boolean isExpired() { return LocalDate.now().isAfter(endDate); }

    public Payment unusedPayment() {
        for (Payment p : payments) if (p.getStatus().equals("Paid")) return p;
        return null;
    }

    public int getMembershipId() { return membershipId; }
    public String getPlanType() { return planType; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getStatus() { return status; }
    public List<Payment> getPayments() { return payments; }
    public List<GuestPass> getGuestPasses() { return guestPasses; }
}

class Payment implements java.io.Serializable {
    private static final long serialVersionUID = -2187253495280286652L; // keeps old gym.dat readable
    private final int paymentId;
    private final String customerName;
    private double amount;
    private LocalDate paymentDate;
    private String status = "Pending";
    private Voucher voucher;

    public Payment(int paymentId, String customerName, double amount) {
        this.paymentId = paymentId;
        this.customerName = customerName;
        this.amount = amount;
    }

    public double computeTotal() {
        return voucher == null ? amount : Math.max(0, amount - voucher.getDiscountAmount());
    }

    public void recordPayment() {
        amount = computeTotal();
        paymentDate = LocalDate.now();
        status = "Paid";
        if (voucher != null) voucher.markAsUsed();
    }

    public String generateReceipt() {
        return "Receipt #" + paymentId + "\nMember: " + customerName + "\nDate: " + paymentDate
                + "\nVoucher: " + (voucher == null ? "None" : voucher.getVoucherCode()) + "\nTotal: PHP " + amount;
    }

    public void setVoucher(Voucher voucher) { this.voucher = voucher; }
    public Voucher getVoucher() { return voucher; }
    public void markApplied() { status = "Applied to renewal"; }
    public int getPaymentId() { return paymentId; }
    public String getCustomerName() { return customerName; }
    public double getAmount() { return amount; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public String getStatus() { return status; }
}

class Voucher implements java.io.Serializable {
    private final String voucherCode;
    private final double discountAmount;
    private final LocalDate expiryDate;
    private boolean isUsed = false;

    public Voucher(String code, double discount, LocalDate expiry) {
        voucherCode = code;
        discountAmount = discount;
        expiryDate = expiry;
    }

    public boolean validate() { return !isUsed && !LocalDate.now().isAfter(expiryDate); }
    public void markAsUsed() { isUsed = true; }
    public String getVoucherCode() { return voucherCode; }
    public double getDiscountAmount() { return discountAmount; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public boolean isUsed() { return isUsed; }
}

class FitnessGoal implements java.io.Serializable {
    private final int goalId;
    private String description;
    private LocalDate targetDate;
    private String status = "Ongoing";
    private String reward = "";
    private Trainer trainer; // the trainer who created this goal (Part 4.3: Trainer creates FitnessGoal)
    private final List<WorkoutProgress> progress = new ArrayList<>();

    public FitnessGoal(int goalId) { this.goalId = goalId; }

    public void createGoal(String description, LocalDate targetDate) { updateGoal(description, targetDate); }

    public void updateGoal(String description, LocalDate targetDate) {
        Check.filled(description);
        this.description = description;
        this.targetDate = targetDate;
    }

    public void markCompleted() { status = "Completed"; }
    public int getGoalId() { return goalId; }
    public String getDescription() { return description; }
    public LocalDate getTargetDate() { return targetDate; }
    public String getStatus() { return status; }
    public String getReward() { return reward; }
    public void setReward(String reward) { this.reward = reward; }
    public Trainer getTrainer() { return trainer; }
    public void setTrainer(Trainer trainer) { this.trainer = trainer; }
    public List<WorkoutProgress> getProgress() { return progress; }
}

class WorkoutProgress implements java.io.Serializable {
    private static final long serialVersionUID = 5166483738100480730L; // keeps old gym.dat readable
    private final int progressId;
    private LocalDate recordDate;
    private String workoutDone;
    private String notes;

    public WorkoutProgress(int progressId) { this.progressId = progressId; }
    public int getProgressId() { return progressId; }
    public LocalDate getRecordDate() { return recordDate; }
    public String getWorkoutDone() { return workoutDone; }
    public String getNotes() { return notes; }

    public void recordProgress(String workoutDone, String notes) {
        Check.filled(workoutDone);
        this.workoutDone = workoutDone;
        this.notes = notes;
        recordDate = LocalDate.now();
    }

    public String viewProgress() {
        return "#" + progressId + " " + recordDate + ": " + workoutDone + (notes.isEmpty() ? "" : " - " + notes);
    }
}

class TrainerAppointment implements java.io.Serializable {
    private final int appointmentId;
    private LocalDate appointmentDate;
    private String timeSlot;
    private String status = "Pending";

    public TrainerAppointment(int appointmentId, LocalDate date, String timeSlot) {
        Check.filled(timeSlot);
        this.appointmentId = appointmentId;
        this.appointmentDate = date;
        this.timeSlot = timeSlot;
    }

    public void book() { status = "Booked"; }
    public void cancel() { status = "Cancelled"; }

    public void reschedule(LocalDate date, String timeSlot) {
        Check.that(status.equals("Booked"), "Only booked appointments can be rescheduled.");
        Check.filled(timeSlot);
        this.appointmentDate = date;
        this.timeSlot = timeSlot;
    }

    public int getAppointmentId() { return appointmentId; }
    public LocalDate getAppointmentDate() { return appointmentDate; }
    public String getTimeSlot() { return timeSlot; }
    public String getStatus() { return status; }
}

class GuestPass implements java.io.Serializable {
    private final int passId;
    private final String guestName;
    private final LocalDate visitDate;
    private String status = "Pending";

    public GuestPass(int passId, String guestName, LocalDate visitDate) {
        Check.filled(guestName);
        this.passId = passId;
        this.guestName = guestName;
        this.visitDate = visitDate;
    }

    public void issuePass() { status = "Issued"; }
    public void cancelPass() { status = "Cancelled"; }
    public int getPassId() { return passId; }
    public String getGuestName() { return guestName; }
    public LocalDate getVisitDate() { return visitDate; }
    public String getStatus() { return status; }
}

class EquipmentReservation implements java.io.Serializable {
    private final int reservationId;
    private final String equipmentName;
    private final LocalDate reservationDate;
    private String status = "Pending";

    public EquipmentReservation(int reservationId, String equipmentName, LocalDate date) {
        Check.filled(equipmentName);
        this.reservationId = reservationId;
        this.equipmentName = equipmentName;
        this.reservationDate = date;
    }

    public void reserve() { status = "Reserved"; }
    public void cancelReservation() { status = "Cancelled"; }
    public int getReservationId() { return reservationId; }
    public String getEquipmentName() { return equipmentName; }
    public LocalDate getReservationDate() { return reservationDate; }
    public String getStatus() { return status; }
}

// Everything the app keeps between runs (saved to gym.dat)
class GymData implements java.io.Serializable {
    List<User> users;
    List<Voucher> vouchers;
    int nextId;
    java.util.LinkedHashMap<String, Integer> planMonths;
    java.util.LinkedHashMap<String, Double> planFees;
}

public class App {
    public static void main(String[] args) {
        GymGUI.main(args);
    }
}