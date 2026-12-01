package com.scc;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.DatabaseInitializer;
import com.scc.dao.ReservationDao;
import com.scc.dao.UserDao;
import com.scc.ui.Authentication;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        // 1. Initialize Database & Tables (users, activity_logs, reservations)
        DatabaseInitializer.initializeDatabase();

        // 2. Instantiate DAOs & Shared Utilities
        ActivityLogDao activityLogDao = new ActivityLogDao();
        UserDao userDao = new UserDao(activityLogDao);
        ReservationDao reservationDao = new ReservationDao(activityLogDao);
        Scanner scanner = new Scanner(System.in);

        // 3. Delegate execution to Authentication UI handler
        Authentication auth = new Authentication(userDao, activityLogDao, reservationDao, scanner);
        auth.start();

        scanner.close();
    }
}
