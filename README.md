# 🚗 Smart Parking Booking & Optimization System

> **Course Project:** Data Structures and Algorithms (DSA)
> **Track:** Track A – Real-World Applications
> **Team Size:** 2 Members

## 📌 Overview
The **Smart Parking Booking & Optimization System** is an algorithmic simulation and management application designed to solve real-world parking allocation challenges in large-scale facilities (e.g., shopping malls, airports, smart buildings).

Rather than relying on basic sequential searches, this project investigates and implements advanced **Data Structures and Algorithms** to handle high-frequency time-window reservations, optimal slot assignment (closest distance & vehicle-size matching), and real-time indoor pathfinding.

---

## 🧠 Core Algorithmic Problems & Solutions

To demonstrate technical depth and computational efficiency, the system addresses three main algorithmic challenges:

| Problem Domain | Naive Approach (Baseline) | Optimized DSA Approach | Time Complexity (Optimized) |
| :--- | :--- | :--- | :--- |
| **1. Time-Interval Booking & Conflict Detection** | Linear scan over an array/list of bookings | **Interval Tree** (Augmented BST) | $O(\log N + k)$ per query |
| **2. Optimal Slot Allocation (Nearest & Best-Fit)** | Full scan of all parking slots | **Min-Heap (Priority Queue)** + **Hash Map** | $O(1)$ peek, $O(\log M)$ update |
| **3. Indoor Navigation to Assigned Slot** | Breadth-First Search (BFS) / Dijkstra | **A\* Search Algorithm** (Manhattan/Euclidean Heuristic) | $O(E \log V)$ (significantly fewer explored nodes) |

*(Where $N$ = number of active bookings, $M$ = total parking slots, $k$ = overlapping intervals, $V, E$ = graph vertices and edges).*

---

## ✨ Key Features
* **Time-Window Reservation Engine:** Supports advance bookings $[t_{start}, t_{end}]$ with instant conflict resolution and dynamic cancellations.
* **Multi-Constraint Allocation:** Matches vehicles (`Compact`, `Standard`, `SUV`) to appropriate slots while minimizing walking distance to elevators/exits.
* **Visual Indoor Pathfinding:** Models the parking facility as a weighted grid graph with obstacles and one-way lanes, rendering the shortest path dynamically.
* **Interactive GUI Simulator:** Visualizes parking lot occupancy, time-slot timelines, and step-by-step pathfinding.
* **Built-in Benchmarking Suite:** Stress-tests the system with synthetic datasets up to $100,000+$ booking requests to compare execution time and memory overhead between Baseline and Optimized algorithms.

---

## 📂 Project Structure
```text
Project DSA/
├── README.md
├── Plan&Guide_ParkingBooking.md       # Phạm vi và phân công
└── Parking-Booking-System/           # Repo ứng dụng
    ├── database/                     # SQL, dữ liệu demo và mẫu JDBC
    ├── backend/
    │   ├── src/                      # Java, Swing và thuật toán
    │   ├── tests/                    # Kiểm thử
    │   └── benchmark/                # Sinh dữ liệu và vẽ biểu đồ
    ├── report/                       # Báo cáo Hoàng, Huy và kết quả đo
    ├── run.ps1
    └── README.md
```

---

## 👥 Team Responsibilities

* **Member 1 (Time & Space Indexing Lead):**
  * Implemented the **Interval Tree** for time-window scheduling and **Min-Heap + Hash Map** for optimal slot allocation.
  * Developed the **Baseline** linear algorithms and the **Benchmarking Suite** ($N = 10^3 \rightarrow 10^5$).
  * Conducted complexity analysis and experimental performance evaluation.

* **Member 2 (Graph Pathfinding & Visualization Lead):**
  * Modeled the parking layout as a **Weighted Grid Graph** and implemented **A\*** and **Dijkstra** pathfinding algorithms.
  * Built the **GUI Simulator** for interactive booking, real-time map updates, and visual algorithm tracing.
  * Handled edge-case testing, system integration, and technical report formatting.

---

## 🚀 Chạy dự án

Mã nguồn hiện tại nằm trong [Parking-Booking-System](Parking-Booking-System/README.md). Dùng Java 17 trở lên, Java Swing, MySQL 8.4 và MySQL Connector/J 8.4.0.

1. Tạo database demo theo [hướng dẫn SQL](Parking-Booking-System/database/README.md). Chạy theo thứ tự `01 → 02 → 04 → 05 → 06 → 07 → 08 → 03` trên database demo riêng.
2. Trong `Parking-Booking-System`, sao chép `database/db.properties.example` thành `db.properties` và điền thông tin kết nối MySQL.
3. Đặt Connector/J vào `lib/` rồi chạy `.\run.ps1 -Customer` để đăng nhập và đặt chỗ. Dùng `.\run.ps1 -Demo` để mở mô phỏng tìm đường hoặc `.\run.ps1 -Test` để chạy bộ kiểm thử thuật toán. Hai chế độ này chạy trực tiếp bằng JDK.

Xem [kế hoạch triển khai](Plan%26Guide_ParkingBooking.md) để biết phạm vi từng giai đoạn và [README ứng dụng](Parking-Booking-System/README.md) để chạy benchmark và xuất biểu đồ.
