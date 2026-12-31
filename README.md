# seng271-team03-timetable
# Department Course Timetable Management System
*SENG 271 — Team 03*

Console-based Java application that reads course, instructor, room, and constraint files to build a weekly timetable for our department.

## Team Members
| Role | Name | GitHub Username |
| :--- | :--- | :--- |
| Member A | Tuna Eser | tuna645 |
| Member B | Levent Gürel | LeventG08 |

## Google Drive
- Project Folder: https://drive.google.com/drive/u/0/folders/1fI58xLvDKoqY5at4-DjDKZMcVXO8ltHs

## Requirements
- Java JDK 21 or 25
- No external libraries

## How to Compile and Run
Run these commands from the project root folder:

```bash
javac -d out src/*.java
java -cp out Main
```

Or open the folder in IntelliJ IDEA, mark `src/` as Sources Root, select JDK 21/25, and run `Main.java`.

## Input Files (`data/`)
- `data/instructors.txt` — instructor ID, name, unavailable slots, preferred slots (`;` separated)
- `data/rooms.csv` — room ID, type (`Classroom` / `Laboratory`), capacity (`,` separated)
- `data/courses.csv` — course code, title, year (1-4), instructor ID, theory hours, lab hours, student count, room type (`,` separated)
- `data/constraints.txt` — special requests such as `FIXED_TIME`, `SPECIFIC_ROOM`, `INST_UNAVAILABLE`, `LAB_BEFORE_THEORY` (`;` separated)

## Menu Options
1. Load input data
2. Generate timetable automatically
3. View timetable by year group
4. View all scheduled sessions
5. View unscheduled sessions and warnings
6. Modify / remove an assignment
7. Generate classroom request email
8. Save timetable to file
0. Exit

## Outputs (`output/`)
- `output/timetable.txt` — weekly timetable grids (Years 1-4), scheduled sessions, unscheduled sessions, and warnings
- `output/classroom_request_<COURSE_CODE>.txt` — classroom/lab request email draft for `NO ROOM` sessions

## Project Structure
- `src/` — Java source files (`Main`, `Scheduler`, `Timetable`, `Course`, `Session`, `Instructor`, `Room`, `TimeSlot`)
- `data/` — input CSV and TXT files
- `output/` — generated timetables and email drafts
- `docs/` — SRS, SDD, team agreement, and test results

## Known Limitations
- The scheduler assigns each session to the first valid slot and room it finds without backtracking, so an early placement can sometimes block a later session.
