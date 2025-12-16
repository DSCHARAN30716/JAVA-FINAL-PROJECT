# Loan Planner Application (Java)

## 📌 Project Overview
The **Loan Planner Application** is a Java-based CLI program that calculates a loan amortization schedule and evaluates **interest savings due to prepayments**.  
It reads loan and prepayment data from a **CSV file**, applies **object-oriented design principles**, and generates detailed reports in multiple formats.

This project is designed to meet **academic assessment and PPT checklist requirements**.

---

## 🎯 Features
- EMI calculation using fixed interest rate
- Supports **multiple prepayments**
- Compares:
  - Normal loan schedule
  - Prepaid loan schedule
- Calculates **interest saved**
- Generates:
  - CSV amortization report
  - TXT interest savings report
  - Serialized loan object
  - Application log file

---

## 🏗️ Architecture & Design

### OOP Concepts Used
- **Encapsulation** – Domain models (`Installment`, `Prepayment`)
- **Abstraction** – Abstract class `Loan`
- **Inheritance** – `HomeLoan` extends `Loan`
- **Polymorphism** – `RatePolicy` interface

### Design Pattern
- **Strategy Pattern**
  - `RatePolicy` defines interest calculation strategy
  - `FixedRatePolicy` implements fixed-rate logic

---

## 📂 Project Structure
