/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package gui;

import models.*;
import java.util.List;
import java.util.Map;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import models.Appointment;
import models.Timeslot;
import utils.FileUtils;
import utils.ValidationUtils;

/**
 *
 * @author User
 */
public class StudentDashboard extends javax.swing.JFrame {
    private Student student;
    /**
     * Creates new form StudentDashboard
     */
    public StudentDashboard(Student student) {
        this.student = student;
        initComponents();
        initializeData();
        initializeTables();
        initializeSubjectFilter();
        refreshData();
        setLocationRelativeTo(null);
    }
    
    private void initializeData() {
        setTitle("Student Dashboard - " + student.getName());
        refreshData();
    }
    
    private void initializeTables() {
        DefaultTableModel timeslotModel = (DefaultTableModel) timeslotTable.getModel();
        DefaultTableModel appointmentModel = (DefaultTableModel) appointmentTable.getModel();
        
        loadAvailableTimeslots(timeslotModel);
        loadStudentAppointments(appointmentModel);
        
        refreshSupervisorTable();
    }
    
    private void refreshSupervisorTable() {
        DefaultTableModel model = (DefaultTableModel) supervisorsTable.getModel();
        model.setRowCount(0);

        Map<String, List<String>> assignments = FileUtils.readAssignments();
        List<String> supervisorIds = assignments.get(student.getUsername());

        if (supervisorIds != null && !supervisorIds.isEmpty()) {
            List<User> users = FileUtils.readUsers();
            for (User user : users) {
                if (user instanceof Supervisor && supervisorIds.contains(user.getUsername())) {
                    Supervisor supervisor = (Supervisor) user;
                    model.addRow(new Object[]{
                        supervisor.getName(),
                        supervisor.getEmail(), 
                        supervisor.getDepartment(),
                        supervisor.getSubject()
                    });
                }
            }
        } else {
            // 如果没有分配导师，显示提示信息
            model.addRow(new Object[]{
                "Not Assigned",
                "N/A", 
                "N/A",
                "N/A"
            });
        }
    }
    
    private void loadAvailableTimeslots(DefaultTableModel model) {
        model.setRowCount(0);
        List<Timeslot> timeslots = FileUtils.readTimeslots();
        Map<String, List<String>> assignments = FileUtils.readAssignments();
        List<String> supervisorIds = assignments.get(student.getUsername());
        List<User> users = FileUtils.readUsers();

        String selectedSubject = "All Subjects";
        if (subjectFilterComboBox != null && subjectFilterComboBox.getSelectedItem() != null) {
            selectedSubject = (String) subjectFilterComboBox.getSelectedItem();
        }

        // 调试信息
        System.out.println("Loading timeslots for student: " + student.getUsername());
        System.out.println("Assigned supervisors: " + supervisorIds);
        System.out.println("Selected subject filter: " + selectedSubject);

        for (Timeslot timeslot : timeslots) {
            if (!timeslot.isAvailable()) continue;

            for (User user : users) {
                if (user instanceof Supervisor && user.getUsername().equals(timeslot.getSupervisorId())) {
                    Supervisor sup = (Supervisor) user;

                    // 检查学生是否有权限预约该导师的时间槽
                    boolean hasAccess = supervisorIds != null && supervisorIds.contains(sup.getUsername());

                    if (hasAccess) {
                        boolean subjectMatches = "All Subjects".equals(selectedSubject) || 
                                               selectedSubject.equals(sup.getSubject());

                        if (subjectMatches) {
                            model.addRow(new Object[]{
                                timeslot.getDate(), 
                                timeslot.getTime(), 
                                sup.getName(),
                                sup.getSubject()
                            });
                            System.out.println("Added timeslot: " + timeslot.getDate() + " " + timeslot.getTime() + 
                                             " with supervisor: " + sup.getName() + " (" + sup.getSubject() + ")");
                        }
                    }
                    break;
                }
            }
        }

        // 如果没有找到时间槽，显示提示信息
        if (model.getRowCount() == 0) {
            model.addRow(new Object[]{
                "No available timeslots", 
                "", 
                "Please check back later",
                ""
            });
            System.out.println("No available timeslots found for the current filter");
        }
    }

    private void loadStudentAppointments(DefaultTableModel model) {
        model.setRowCount(0);
        List<Appointment> appointments = FileUtils.readAppointments();
        List<User> users = FileUtils.readUsers();

        Map<String, String> supervisorNames = new java.util.HashMap<>();
        for (User user : users) {
            if (user instanceof Supervisor) {
                supervisorNames.put(user.getUsername(), user.getName());
            }
        }

        boolean hasAppointments = false;

        for (Appointment appt : appointments) {
            if (appt.getStudentId().equals(student.getUsername())) {
                String supervisorName = supervisorNames.getOrDefault(appt.getSupervisorId(), "Unknown Supervisor");

                // 修正列顺序以匹配表格模型
                model.addRow(new Object[]{
                    appt.getDate(),                    // Date
                    appt.getTime(),                    // Time
                    supervisorName,                    // Supervisor
                    appt.getPurpose(),                 // Purpose
                    appt.getStatus(),                  // Status
                    appt.getFeedback() != null ? appt.getFeedback() : "No feedback"  // Feedback
                });
                hasAppointments = true;
            }
        }

        if (!hasAppointments) {
            model.addRow(new Object[]{
                "No appointments", 
                "", 
                "",
                "Book your first appointment!",
                "", 
                ""
            });
        }
    }

    private void bookAppointment(JTable timeslotTable, DefaultTableModel model) {
        int selectedRow = timeslotTable.getSelectedRow();
        if (selectedRow >= 0) {
            String date = (String) model.getValueAt(selectedRow, 0);
            String time = (String) model.getValueAt(selectedRow, 1);
            String supervisorName = (String) model.getValueAt(selectedRow, 2);

            String purpose = JOptionPane.showInputDialog(this, 
                "Enter appointment purpose:", "Book Appointment", JOptionPane.QUESTION_MESSAGE);

            if (purpose != null && !purpose.trim().isEmpty()) {
                purpose = purpose.trim();

                String appointmentId = FileUtils.generateAppointmentId();

                // 通过导师姓名找到对应的导师ID
                String supervisorId = null;
                List<User> users = FileUtils.readUsers();
                for (User user : users) {
                    if (user instanceof Supervisor && user.getName().equals(supervisorName)) {
                        supervisorId = user.getUsername();
                        break;
                    }
                }

                if (supervisorId != null) {
                    // 检查是否已经预约了相同的时间段
                    List<Appointment> existingAppointments = FileUtils.readAppointments();
                    boolean hasConflict = false;
                    for (Appointment appt : existingAppointments) {
                        if (appt.getStudentId().equals(student.getUsername()) && 
                            appt.getDate().equals(date) && appt.getTime().equals(time) &&
                            !appt.getStatus().equals("cancelled")) {
                            hasConflict = true;
                            break;
                        }
                    }

                    if (hasConflict) {
                        JOptionPane.showMessageDialog(this, 
                            "You already have an appointment at this time!", 
                            "Booking Conflict", JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    Appointment appointment = new Appointment(appointmentId, student.getUsername(), 
                        supervisorId, date, time, purpose);

                    existingAppointments.add(appointment);
                    FileUtils.writeAppointments(existingAppointments);

                    // 更新时间槽状态
                    List<Timeslot> timeslots = FileUtils.readTimeslots();
                    for (Timeslot ts : timeslots) {
                        if (ts.getSupervisorId().equals(supervisorId) && 
                            ts.getDate().equals(date) && ts.getTime().equals(time)) {
                            ts.setAvailable(false);
                            break;
                        }
                    }
                    FileUtils.writeTimeslots(timeslots);

                    JOptionPane.showMessageDialog(this, "Appointment booked successfully!");

                    // 刷新数据并重新初始化科目过滤器
                    initializeSubjectFilter();
                    refreshData();
                } else {
                    JOptionPane.showMessageDialog(this, 
                        "Error: Could not find supervisor information. Please try again.", 
                        "Booking Error", JOptionPane.ERROR_MESSAGE);
                }
            } else if (purpose != null) {
                JOptionPane.showMessageDialog(this, 
                    "Purpose cannot be empty!", 
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            }
        } else {
            JOptionPane.showMessageDialog(this, 
                "Please select a timeslot to book", 
                "Selection Required", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void cancelAppointment(JTable appointmentTable, DefaultTableModel model) {
        int selectedRow = appointmentTable.getSelectedRow();
        if (selectedRow >= 0) {
            String status = (String) model.getValueAt(selectedRow, 4); // Status 现在是第4列

            if ("approved".equalsIgnoreCase(status)) {
                JOptionPane.showMessageDialog(this, 
                    "Cannot cancel an approved appointment. Please contact your supervisor.",
                    "Cancellation Not Allowed", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if ("cancelled".equalsIgnoreCase(status)) {
                JOptionPane.showMessageDialog(this, 
                    "This appointment is already cancelled.",
                    "Already Cancelled", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            String date = (String) model.getValueAt(selectedRow, 0);      // Date
            String time = (String) model.getValueAt(selectedRow, 1);      // Time
            String purpose = (String) model.getValueAt(selectedRow, 3);   // Purpose 现在是第3列

            int confirm = JOptionPane.showConfirmDialog(this, 
                "Are you sure you want to cancel this appointment?\n\n" +
                "Date: " + date + "\n" +
                "Time: " + time + "\n" +
                "Purpose: " + purpose, 
                "Confirm Cancellation", JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                List<Appointment> appointments = FileUtils.readAppointments();
                List<Timeslot> timeslots = FileUtils.readTimeslots();

                Appointment appointmentToUpdate = null;
                for (Appointment appt : appointments) {
                    if (appt.getStudentId().equals(student.getUsername()) && 
                        appt.getDate().equals(date) && 
                        appt.getTime().equals(time) &&
                        appt.getPurpose().equals(purpose)) {
                        appointmentToUpdate = appt;
                        break;
                    }
                }

                if (appointmentToUpdate != null) {
                    // 更新预约状态为取消
                    appointmentToUpdate.setStatus("cancelled");

                    // 释放时间槽
                    String supervisorId = appointmentToUpdate.getSupervisorId();
                    for (Timeslot ts : timeslots) {
                        if (ts.getSupervisorId().equals(supervisorId) && 
                            ts.getDate().equals(date) && 
                            ts.getTime().equals(time)) {
                            ts.setAvailable(true);
                            break;
                        }
                    }

                    FileUtils.writeAppointments(appointments);
                    FileUtils.writeTimeslots(timeslots);

                    JOptionPane.showMessageDialog(this, 
                        "Appointment cancelled successfully!", 
                        "Cancellation Successful", JOptionPane.INFORMATION_MESSAGE);

                    // 刷新数据并重新初始化科目过滤器
                    initializeSubjectFilter();
                    refreshData();
                } else {
                    JOptionPane.showMessageDialog(this, 
                        "Error: Could not find the appointment to cancel.", 
                        "Cancellation Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        } else {
            JOptionPane.showMessageDialog(this, 
                "Please select an appointment to cancel", 
                "Selection Required", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void refreshData() {
        int selectedIndex = tabbedPane.getSelectedIndex();

        System.out.println("Refreshing tab: " + selectedIndex);

        switch (selectedIndex) {
            case 0 -> { // Dashboard Tab
                if (student != null) {
                    lblUsername.setText(student.getUsername());
                    lblName.setText(student.getName());
                    lblEmail.setText(student.getEmail());
                    lblIntake.setText(student.getIntake());
                    lblProgram.setText(student.getProgram());
                    welcomeLabel.setText("Welcome, " + student.getName());
                }
            }
            case 1 -> { // Appointments Tab
                // 重新初始化科目过滤器以确保数据最新
                initializeSubjectFilter();

                DefaultTableModel timeslotModel = (DefaultTableModel) timeslotTable.getModel();
                DefaultTableModel appointmentModel = (DefaultTableModel) appointmentTable.getModel();
                loadAvailableTimeslots(timeslotModel);
                loadStudentAppointments(appointmentModel);

                // 强制表格重绘
                timeslotTable.repaint();
                appointmentTable.repaint();
            }
            case 2 -> { // Supervisor Tab
                refreshSupervisorTable();
                supervisorsTable.repaint();
            }
        }
    }
    
    private void initializeSubjectFilter() {
        subjectFilterComboBox.removeAllItems();
        subjectFilterComboBox.addItem("All Subjects");

        // 获取分配给当前学生的导师列表
        Map<String, List<String>> assignments = FileUtils.readAssignments();
        List<String> supervisorIds = assignments.get(student.getUsername());

        if (supervisorIds == null || supervisorIds.isEmpty()) {
            System.out.println("No supervisors assigned to student: " + student.getUsername());
            return;
        }

        List<User> users = FileUtils.readUsers();
        java.util.Set<String> addedSubjects = new java.util.HashSet<>();

        for (User user : users) {
            if (user instanceof Supervisor && supervisorIds.contains(user.getUsername())) {
                Supervisor sup = (Supervisor) user;
                String subject = sup.getSubject();

                if (subject != null && !subject.trim().isEmpty() && !addedSubjects.contains(subject)) {
                    subjectFilterComboBox.addItem(subject);
                    addedSubjects.add(subject);
                    System.out.println("Added subject filter: " + subject + " for supervisor: " + sup.getName());
                }
            }
        }

        // 调试信息
        System.out.println("Total subjects available for filtering: " + (subjectFilterComboBox.getItemCount() - 1));
    }

    private void logout() {
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to logout?", "Confirm Logout", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            new Login().setVisible(true);
            dispose();
        }
    }

    private void exitApplication() {
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to exit?", "Confirm Exit", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            System.exit(0);
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        tabbedPane = new javax.swing.JTabbedPane();
        dashboardPanel = new javax.swing.JPanel();
        headerPanel = new javax.swing.JPanel();
        welcomeLabel = new javax.swing.JLabel();
        infoPanel = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        lblUsername = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        lblName = new javax.swing.JLabel();
        jLabel1 = new javax.swing.JLabel();
        lblEmail = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        lblIntake = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        lblProgram = new javax.swing.JLabel();
        appointmentsPanel = new javax.swing.JPanel();
        jSplitPane1 = new javax.swing.JSplitPane();
        avalaiblePanel = new javax.swing.JPanel();
        jLabel11 = new javax.swing.JLabel();
        jPanel1 = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        timeslotTable = new javax.swing.JTable();
        filterPanel = new javax.swing.JPanel();
        jLabel7 = new javax.swing.JLabel();
        subjectFilterComboBox = new javax.swing.JComboBox<>();
        btnBook = new javax.swing.JButton();
        myAppoinmentsPanel = new javax.swing.JPanel();
        jScrollPane2 = new javax.swing.JScrollPane();
        appointmentTable = new javax.swing.JTable();
        btnCancelAppoinment = new javax.swing.JButton();
        supervisorPanel = new javax.swing.JPanel();
        jLabel6 = new javax.swing.JLabel();
        jScrollPane3 = new javax.swing.JScrollPane();
        supervisorsTable = new javax.swing.JTable();
        jMenuBar1 = new javax.swing.JMenuBar();
        jMenu1 = new javax.swing.JMenu();
        logoutItem = new javax.swing.JMenuItem();
        exitItem = new javax.swing.JMenuItem();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setPreferredSize(new java.awt.Dimension(800, 700));

        tabbedPane.setToolTipText("");
        tabbedPane.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        dashboardPanel.setToolTipText("");
        dashboardPanel.setLayout(new java.awt.BorderLayout());

        headerPanel.setBackground(java.awt.Color.white);
        headerPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(15, 15, 15, 15));
        headerPanel.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        headerPanel.setLayout(new java.awt.BorderLayout());

        welcomeLabel.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        welcomeLabel.setForeground(new java.awt.Color(0, 102, 204));
        welcomeLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        welcomeLabel.setText("Welcome, NAME");
        headerPanel.add(welcomeLabel, java.awt.BorderLayout.CENTER);

        dashboardPanel.add(headerPanel, java.awt.BorderLayout.NORTH);

        infoPanel.setBackground(java.awt.Color.white);
        infoPanel.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Student Information", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 0, 12), new java.awt.Color(0, 102, 204))); // NOI18N
        infoPanel.setLayout(new java.awt.GridLayout(5, 2, 15, 15));

        jLabel2.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel2.setHorizontalAlignment(javax.swing.SwingConstants.TRAILING);
        jLabel2.setText("Username:");
        jLabel2.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        jLabel2.setHorizontalTextPosition(javax.swing.SwingConstants.LEADING);
        infoPanel.add(jLabel2);
        infoPanel.add(lblUsername);

        jLabel3.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel3.setHorizontalAlignment(javax.swing.SwingConstants.TRAILING);
        jLabel3.setText("Name:");
        jLabel3.setHorizontalTextPosition(javax.swing.SwingConstants.LEADING);
        infoPanel.add(jLabel3);
        infoPanel.add(lblName);

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel1.setHorizontalAlignment(javax.swing.SwingConstants.TRAILING);
        jLabel1.setText("Email:");
        jLabel1.setHorizontalTextPosition(javax.swing.SwingConstants.LEADING);
        infoPanel.add(jLabel1);
        infoPanel.add(lblEmail);

        jLabel4.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel4.setHorizontalAlignment(javax.swing.SwingConstants.TRAILING);
        jLabel4.setText("Intake:");
        jLabel4.setHorizontalTextPosition(javax.swing.SwingConstants.LEADING);
        infoPanel.add(jLabel4);
        infoPanel.add(lblIntake);

        jLabel5.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel5.setHorizontalAlignment(javax.swing.SwingConstants.TRAILING);
        jLabel5.setText("Program:");
        jLabel5.setHorizontalTextPosition(javax.swing.SwingConstants.LEADING);
        infoPanel.add(jLabel5);
        infoPanel.add(lblProgram);

        dashboardPanel.add(infoPanel, java.awt.BorderLayout.CENTER);

        tabbedPane.addTab("Dashboard", dashboardPanel);

        appointmentsPanel.setBackground(java.awt.Color.white);
        appointmentsPanel.setLayout(new java.awt.BorderLayout());

        jSplitPane1.setBackground(java.awt.Color.white);
        jSplitPane1.setDividerLocation(300);
        jSplitPane1.setOrientation(javax.swing.JSplitPane.VERTICAL_SPLIT);

        avalaiblePanel.setBackground(java.awt.Color.white);
        avalaiblePanel.setLayout(new java.awt.BorderLayout());

        jLabel11.setBackground(java.awt.Color.white);
        jLabel11.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel11.setForeground(new java.awt.Color(0, 102, 204));
        jLabel11.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel11.setText("Appointment Management");
        avalaiblePanel.add(jLabel11, java.awt.BorderLayout.PAGE_START);

        jPanel1.setBackground(java.awt.Color.white);
        jPanel1.setLayout(new java.awt.BorderLayout());

        jScrollPane1.setBackground(java.awt.Color.white);

        timeslotTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Date", "Time", "Supervisor", "Subject"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        timeslotTable.setRowHeight(25);
        timeslotTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        timeslotTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jScrollPane1.setViewportView(timeslotTable);

        jPanel1.add(jScrollPane1, java.awt.BorderLayout.CENTER);

        filterPanel.setBackground(java.awt.Color.white);
        filterPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));

        jLabel7.setText("Filter by Subject: ");
        filterPanel.add(jLabel7);

        subjectFilterComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All Subjects" }));
        subjectFilterComboBox.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                subjectFilterComboBoxActionPerformed(evt);
            }
        });
        filterPanel.add(subjectFilterComboBox);

        jPanel1.add(filterPanel, java.awt.BorderLayout.PAGE_START);

        avalaiblePanel.add(jPanel1, java.awt.BorderLayout.CENTER);

        btnBook.setBackground(new java.awt.Color(0, 153, 76));
        btnBook.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnBook.setForeground(java.awt.Color.white);
        btnBook.setText("Book Appointment");
        btnBook.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnBookActionPerformed(evt);
            }
        });
        avalaiblePanel.add(btnBook, java.awt.BorderLayout.PAGE_END);

        jSplitPane1.setTopComponent(avalaiblePanel);

        myAppoinmentsPanel.setLayout(new java.awt.BorderLayout());

        appointmentTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Date", "Time", "Supervisor", "Purpose", "Status", "Feedback"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane2.setViewportView(appointmentTable);

        myAppoinmentsPanel.add(jScrollPane2, java.awt.BorderLayout.CENTER);

        btnCancelAppoinment.setBackground(java.awt.Color.red);
        btnCancelAppoinment.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnCancelAppoinment.setForeground(java.awt.Color.white);
        btnCancelAppoinment.setText("Cancel Appoinment");
        btnCancelAppoinment.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCancelAppoinmentActionPerformed(evt);
            }
        });
        myAppoinmentsPanel.add(btnCancelAppoinment, java.awt.BorderLayout.PAGE_END);

        jSplitPane1.setRightComponent(myAppoinmentsPanel);

        appointmentsPanel.add(jSplitPane1, java.awt.BorderLayout.CENTER);

        tabbedPane.addTab("Appointments", appointmentsPanel);

        supervisorPanel.setBackground(java.awt.Color.white);
        supervisorPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(25, 25, 25, 25));
        supervisorPanel.setLayout(new java.awt.BorderLayout());

        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(0, 102, 204));
        jLabel6.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel6.setText("Your Supervisor");
        supervisorPanel.add(jLabel6, java.awt.BorderLayout.PAGE_START);

        jScrollPane3.setBackground(java.awt.Color.white);

        supervisorsTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Name", "Email", "Department", "Subject"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane3.setViewportView(supervisorsTable);

        supervisorPanel.add(jScrollPane3, java.awt.BorderLayout.CENTER);

        tabbedPane.addTab("Supervisor", supervisorPanel);

        jMenu1.setText("File");

        logoutItem.setText("Logout");
        logoutItem.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                logoutItemActionPerformed(evt);
            }
        });
        jMenu1.add(logoutItem);

        exitItem.setText("Exit");
        exitItem.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                exitItemActionPerformed(evt);
            }
        });
        jMenu1.add(exitItem);

        jMenuBar1.add(jMenu1);

        setJMenuBar(jMenuBar1);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(tabbedPane, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 611, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(tabbedPane, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 413, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnBookActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBookActionPerformed
        DefaultTableModel model = (DefaultTableModel) timeslotTable.getModel();
        bookAppointment(timeslotTable, model);
    }//GEN-LAST:event_btnBookActionPerformed

    private void btnCancelAppoinmentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelAppoinmentActionPerformed
        DefaultTableModel model = (DefaultTableModel) appointmentTable.getModel();
        cancelAppointment(appointmentTable, model);
    }//GEN-LAST:event_btnCancelAppoinmentActionPerformed

    private void logoutItemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logoutItemActionPerformed
        logout();
    }//GEN-LAST:event_logoutItemActionPerformed

    private void exitItemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_exitItemActionPerformed
        exitApplication();
    }//GEN-LAST:event_exitItemActionPerformed

    private void subjectFilterComboBoxActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_subjectFilterComboBoxActionPerformed
        DefaultTableModel model = (DefaultTableModel) timeslotTable.getModel();
        loadAvailableTimeslots(model);
    }//GEN-LAST:event_subjectFilterComboBoxActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTable appointmentTable;
    private javax.swing.JPanel appointmentsPanel;
    private javax.swing.JPanel avalaiblePanel;
    private javax.swing.JButton btnBook;
    private javax.swing.JButton btnCancelAppoinment;
    private javax.swing.JPanel dashboardPanel;
    private javax.swing.JMenuItem exitItem;
    private javax.swing.JPanel filterPanel;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JPanel infoPanel;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JMenu jMenu1;
    private javax.swing.JMenuBar jMenuBar1;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JSplitPane jSplitPane1;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblIntake;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblProgram;
    private javax.swing.JLabel lblUsername;
    private javax.swing.JMenuItem logoutItem;
    private javax.swing.JPanel myAppoinmentsPanel;
    private javax.swing.JComboBox<String> subjectFilterComboBox;
    private javax.swing.JPanel supervisorPanel;
    private javax.swing.JTable supervisorsTable;
    private javax.swing.JTabbedPane tabbedPane;
    private javax.swing.JTable timeslotTable;
    private javax.swing.JLabel welcomeLabel;
    // End of variables declaration//GEN-END:variables
}