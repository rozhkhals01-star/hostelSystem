# Hostel Management System — Team RBMA

**Course:** CSE301 – Software Engineering and Development  
**Institution:** University of Kurdistan Hewlêr (School of Science and Engineering)  
**Instructor:** Ms. Naz Kameran Al Khayat  

---

## Project Overview

The **Hostel Management System** is an internal web-based application designed to streamline bed assignments, check-in/check-out workflows, room and bed inventory management, manual guest billing, and occupancy reporting.

### Core Features
* **Staff Authentication & Role Access:** Secure login for **Receptionists** and **Hostel Managers** with salted password hashing (`US-07`, `NFR-07`).
* **Daily Check-In & Bed Assignment:** Fast arrival dashboard with automatic available-bed assignment and concurrency protection against double-booking (`US-01`, `US-10`, `US-11`).
* **Check-Out & Cancellations:** Balance-verified guest check-out that automatically frees assigned beds, plus pending booking cancellations and no-show handling (`US-06`, `US-12`).
* **Room & Bed Inventory Management:** Manager controls to create, edit, and deactivate rooms and beds (`US-02`, `US-09`).
* **Billing & Guest Charge Portal:** Staff charge/payment tracking (`US-14`, `US-15`) and a read-only internal guest portal to view current charges by booking ID (`US-03`).
* **Reporting & Data Retention:** Real-time daily occupancy report (`US-05`) and automated deletion of guest billing and tracking records 12 months after check-out (`US-17`, `NFR-05`).

---

## Team RBMA

| Member | Student ID | Scrum Role | Primary Focus |
| :--- | :--- | :--- | :--- |
| **Rozh Khals** | `01-24-00463` | Scrum Master | Process, Scrum board, cancellations, data retention, repo & DB setup |
| **Ari Abdulmajeed** | `01-23-00758` | Developer (Backend Lead) | Architecture, sequence diagrams, check-in/check-out, occupancy report |
| **Bawan Mustafa** | `01-24-00598` | Developer (Database & Domain) | Domain/MVC class diagrams, MySQL schema, room/bed inventory, guest portal |
| **Muhammad Hussein Hassan** | `01-23-00769` | Product Owner | Product backlog, user stories, state machine, booking registration, billing |
| **Muhammad Bayar** | `01-23-00469` | Developer (UI & QA) | NFRs, Gantt/risk register, login/security, search, QA & consistency checks |

---

## Tech Stack & Architecture

* **Language:** Object-Oriented Java (`NFR-04`)
* **Database:** MySQL (`NFR-03`)
* **IDE & Version Control:** Visual Studio Code, Git, and GitHub (`NFR-03`, `NFR-04`)
* **Architecture:** 4-Layer Architecture (**Presentation (MVC)** → **Business (Services)** → **Data Access (JDBC Repositories)** → **MySQL Database**)

---

## Repository Structure

```text
hostelSystem/
├── plan/                # Part A planning, requirements, UML models, and architecture PDF
├── src/                 # Java application source code (controllers, services, repositories, domain, views)
├── db/                  # MySQL database schema and seed scripts
├── CODING_STANDARD.md   # Team Java coding and Git workflow rules
└── README.md            # Project documentation


## Prerequisites

- **Java:** JDK 17 or 21
- **Database:** MySQL 8.0+
- **IDE:** Visual Studio Code with the **Extension Pack for Java** (includes Maven and JUnit support)

## How to Install & Set Up

1. **Clone the repository:**
   ```bash
   git clone [https://github.com/rozhkhals01-star/hostelSystem.git](https://github.com/rozhkhals01-star/hostelSystem.git)
   cd hostelSystem