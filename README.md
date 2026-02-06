# 🏨Concurrency-Safe Reservation System

> A production-grade, concurrency-safe hotel booking backend built with distributed locking and defense-in-depth data integrity

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.java.net/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15+-blue.svg)](https://www.postgresql.org/)
[![Redis](https://img.shields.io/badge/Redis-7.0+-red.svg)](https://redis.io/)

## 📋 Table of Contents

- [Overview](#overview)
- [The Problem](#the-problem)
- [The Solution](#the-solution)
- [System Architecture](#system-architecture)
- [Concurrency Guarantees](#concurrency-guarantees)
- [Key Technical Features](#key-technical-features)
- [Technologies](#technologies)
- [Getting Started](#getting-started)
- [Testing](#testing)
- [Future Enhancements](#future-enhancements)

## 🎯 Overview

This is a **backend-only** hotel reservation system designed to handle **high-concurrency booking scenarios** while maintaining **strict data consistency** across distributed systems. Unlike basic CRUD applications, this system focuses on **correctness under race conditions**, implementing distributed locking and defense-in-depth data integrity patterns.

### What Makes This Different

- ✅ **Handles 50+ concurrent booking requests** for the same room without double-booking
- ✅ **Works across multiple JVMs** in distributed environments
- ✅ **Survives failures** at any layer (application, cache, or lock expiration)
- ✅ **Guarantees correctness** even under heavy contention and race conditions

## ❌ The Problem

In concurrent systems, multiple users can attempt to book the same room simultaneously. Naive implementations often suffer from:

```
User A checks availability → Room available ✓
User B checks availability → Room available ✓
User A books the room     → Success
User B books the room     → Success (DOUBLE BOOKING! ❌)
```

Traditional approaches that rely only on application-level checks lead to:
- **Race conditions** between read and write operations
- **Data corruption** in high-concurrency scenarios
- **Double bookings** when multiple instances scale horizontally
- **Lost updates** when transactions overlap

## ✅ The Solution

This system guarantees correctness using **multiple coordinated defensive layers**:

```
┌─────────────────────────────────────────────┐
│  Layer 1: Redis Distributed Lock            │ ← Prevents concurrent access
├─────────────────────────────────────────────┤
│  Layer 2: Availability Check (Inventory)    │ ← Optimization layer
├─────────────────────────────────────────────┤
│  Layer 3: PostgreSQL Exclusion Constraint   │ ← Final source of truth
└─────────────────────────────────────────────┘
```

**Even if Redis fails or locks expire, the database still prevents invalid state.**

## 🏗️ System Architecture

### Core Components

#### 1️⃣ **ReservationService**
- Orchestrates the complete booking workflow
- Acquires and releases distributed locks using Redis
- Ensures safe execution of critical sections
- Coordinates between inventory and persistence layers

#### 2️⃣ **RedisLockManager**
- Implements distributed locking using Redis primitives
- Uses `SET NX PX` for atomic lock acquisition with TTL
- Employs **Lua scripting** for safe lock release (prevents accidental unlocks by wrong owners)
- Provides automatic deadlock prevention via time-to-live expiration

#### 3️⃣ **InventoryService**
- Performs fast availability checks to reduce unnecessary database writes
- Acts as an **optimization layer**, not a source of truth
- Reduces database contention by filtering invalid requests early

#### 4️⃣ **PostgreSQL (Final Authority)**
- Enforces data integrity using **exclusion constraints** on date ranges
- Guarantees no overlapping reservations are ever persisted
- Serves as the ultimate safety net against all race conditions

### Architecture Diagram

```
┌──────────────┐
│   Client     │
└──────┬───────┘
       │
       ▼
┌─────────────────────────────────────────┐
│      ReservationService                 │
│  ┌────────────────────────────────┐    │
│  │ 1. Acquire Lock (Redis)        │    │
│  │ 2. Check Availability          │    │
│  │ 3. Create Reservation          │    │
│  │ 4. Release Lock                │    │
│  └────────────────────────────────┘    │
└───┬─────────────────────┬───────────────┘
    │                     │
    ▼                     ▼
┌─────────────┐    ┌──────────────┐
│   Redis     │    │  PostgreSQL  │
│  (Locks)    │    │ (Persistence)│
└─────────────┘    └──────────────┘
```

## 🔒 Concurrency Guarantees

This system provides **strong consistency guarantees**:

| Scenario | Guarantee |
|----------|-----------|
| **50+ concurrent requests** for same room | ✅ Only ONE successful booking |
| **Lock expires** during transaction | ✅ Database constraint prevents double-booking |
| **Redis becomes unavailable** | ✅ System fails safe (no bookings vs. double bookings) |
| **Application crashes** mid-transaction | ✅ Lock auto-expires, no deadlock |
| **Multiple JVM instances** | ✅ Distributed lock works across all instances |
| **Thread race conditions** | ✅ Safe via Redis atomicity + DB constraints |

### How It Works

```java
// Simplified workflow
1. Acquire distributed lock: "room:101:2024-01-15:2024-01-20"
2. Check availability in inventory service (optimization)
3. Attempt to insert reservation
   → If conflict: PostgreSQL exclusion constraint rejects
   → If success: Booking confirmed
4. Release lock (only if we still own it)
```

## 🚀 Key Technical Features

### Distributed Locking
- **Atomic lock acquisition** using Redis `SET key value NX PX milliseconds`
- **TTL-based deadlock prevention** (locks auto-expire after 5 seconds)
- **Safe lock release** via Lua scripting to prevent race conditions:
  ```lua
  if redis.call("get", KEYS[1]) == ARGV[1] then
      return redis.call("del", KEYS[1])
  else
      return 0
  end
  ```

### Database Constraints
- **PostgreSQL exclusion constraints** using `btree_gist` extension:
  ```sql
  EXCLUDE USING gist (
      room_id WITH =,
      daterange(check_in, check_out, '[)') WITH &&
  )
  ```
- Prevents overlapping date ranges at the database level
- Acts as **final source of truth** regardless of application bugs

### Thread Safety
- **Connection pooling** via HikariCP (thread-safe by design)
- **No shared mutable state** in service layer
- **Thread-safe Redis client** (Jedis) usage with proper resource management
- **Explicit concurrency testing** with `ExecutorService` and `CountDownLatch`

### Defense-in-Depth Design
```
Application Logic      → First line of defense
    ↓
Distributed Locks      → Serializes concurrent access
    ↓
Availability Checks    → Optimization layer
    ↓
Database Constraints   → Absolute source of truth
```

## 🛠️ Technologies

| Category | Technology | Purpose |
|----------|------------|---------|
| **Language** | Java 21 | Modern LTS with virtual threads support |
| **Database** | PostgreSQL 15+ | ACID compliance + exclusion constraints |
| **Cache/Locks** | Redis 7.0+ | Distributed locking + high-speed checks |
| **Redis Client** | Jedis | Thread-safe Redis operations |
| **Database Access** | JDBC | Direct control over transactions |
| **Concurrency** | ExecutorService, CountDownLatch | Stress testing and thread orchestration |
| **Scripting** | Lua | Atomic Redis operations |

## 📦 Getting Started

### Prerequisites

```bash
Java 21+
PostgreSQL 15+
Redis 7.0+
```

### Database Setup

```sql
-- Create extension for date range operations
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- Create rooms table
CREATE TABLE rooms (
    id SERIAL PRIMARY KEY,
    room_number VARCHAR(10) UNIQUE NOT NULL,
    room_type VARCHAR(50),
    price_per_night DECIMAL(10,2)
);

-- Create reservations table with exclusion constraint
CREATE TABLE reservations (
    id SERIAL PRIMARY KEY,
    room_id INTEGER REFERENCES rooms(id),
    guest_name VARCHAR(100),
    check_in DATE NOT NULL,
    check_out DATE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    EXCLUDE USING gist (
        room_id WITH =,
        daterange(check_in, check_out, '[)') WITH &&
    )
);
```

### Configuration

```java
// Update configuration in your application
Database: localhost:5432/hotel_db
Redis: localhost:6379
```

### Running the Application

```bash
# Compile
javac -d bin src/**/*.java

# Run
java -cp bin com.hotel.Main
```

## 🧪 Testing

### Concurrency Stress Test

The system includes a comprehensive stress test that simulates real-world race conditions:

```java
// Simulates 50 concurrent users booking the same room
ExecutorService executor = Executors.newFixedThreadPool(50);
CountDownLatch latch = new CountDownLatch(50);

for (int i = 0; i < 50; i++) {
    executor.submit(() -> {
        try {
            reservationService.createReservation(/* same room, same dates */);
        } finally {
            latch.countDown();
        }
    });
}
```

**Expected Result:** Exactly 1 successful booking, 49 rejections (no exceptions, no corruption)

### Test Scenarios Covered

- ✅ High concurrency (50+ threads)
- ✅ Lock expiration during transaction
- ✅ Database constraint enforcement
- ✅ Graceful failure handling
- ✅ Multi-instance distributed locking

## 🔮 Future Enhancements

- [ ] Implement saga pattern for distributed transactions
- [ ] Add circuit breaker for Redis failures
- [ ] Implement optimistic locking as fallback
- [ ] Add metrics and observability (Prometheus/Grafana)
- [ ] Support for partial date range conflicts
- [ ] Implement reservation cancellation with refund logic
- [ ] Add event sourcing for audit trail

## 📄 License

This project is available under the MIT License.

## 🤝 Contributing

This is a portfolio/learning project demonstrating advanced concurrency patterns. Feel free to fork and experiment!

---

**Built with focus on correctness, consistency, and concurrent systems design principles.**
