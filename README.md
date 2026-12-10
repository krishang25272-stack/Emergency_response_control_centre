# Emergency Response Control Centre

A Java-based emergency dispatch management project developed as part of my Java programming assignments. It provides a desktop interface to manage emergency incidents, assign suitable response units, and track their status.

The project includes a Java Swing GUI as well as a console-based version.

## Features

- Add, search, and manage emergency response units and incidents.
- Support for ambulances, fire engines, repair vans, search drones, and security units.
- Handle medical, fire, infrastructure, search, and security incidents.
- Preview dispatch candidates and assign response units based on suitability and available resources.
- Track incidents through **OPEN**, **ASSIGNED**, and **RESOLVED** states.
- Simulate multiple ongoing responses using Java threads.
- View unit and incident lists, status summaries, and reports.
- Save and load application data using CSV files.

## Technologies and concepts

- **Language:** Java
- **Interface:** Java Swing (with an alternative console interface)
- **Data storage:** CSV files
- **Java concepts:** OOP, inheritance, interfaces, collections, comparators, exception handling, file handling, and multithreading

## How to run

You will need a **Java Development Kit (JDK)** installed, with `java` and `javac` available in your PATH.

### Windows (using the included scripts)

1. Download or clone this repository.
2. Open the project folder.
3. Run `compile.bat` to compile the Java files.
4. Run `run.bat` to launch the GUI.

The compilation script places generated class files in the `out/` folder.

### From a terminal

From the project root, compile using:

```bash
javac -d out -sourcepath src src/Main.java src/ConsoleMain.java TestRunner.java ResponseTest.java
```

Create the `out` directory first if it does not exist.

To start the GUI:

```bash
java -cp out Main
```

To use the console interface instead:

```bash
java -cp out ConsoleMain
```

## Trying the sample data

The repository contains `sample_units.csv`, `sample_incidents.csv`, and `sample_policy.csv`.

1. In the GUI, choose **File > Load** and enter `sample` as the file prefix.
2. Under **Dispatch and resolution**, enter `M01` in **Incident ID**. Click **Preview Dispatch**, then **Dispatch Incident**. The app assigns ambulance `A01`.
3. Replace `M01` with `SC01` and click **Dispatch Incident** to assign security unit `SEC01`.
4. Enter `M01` again and click **Start Response**. A couple of seconds later, enter `SC01` and click **Start Response** again.
5. Open **System Report** while both responses are running.

Each response takes eight seconds. Watch **Active responses** drop from `2` to `1` to `0` as the incidents finish. The report still shows two busy units because the sample starts with two other incidents already assigned.

## Tests

The repository includes `TestRunner.java` and `ResponseTest.java`.

On Windows, compile the project first and then run `run_tests.bat`.

Alternatively:

```bash
java -cp out TestRunner
java -cp out ResponseTest
```

## Project files

| File or folder | Purpose |
| --- | --- |
| `src/` | Java source files for the dispatch logic, GUI, and console interface |
| `src/Main.java` | Entry point for the Swing application |
| `src/ConsoleMain.java` | Entry point for the console application |
| `src/DispatchManager.java` | Main incident and response-unit management logic |
| `src/ControlCentreController.java` | Connects the GUI to the application logic |
| `sample_*.csv` | Sample incidents, units, and dispatch policy |
| `compile.bat`, `run.bat` | Windows compilation and GUI launch scripts |
| `run_tests.bat` | Windows script for running the included tests |

## About

This is a student project built to practise core Java concepts through an emergency response management scenario. The dispatch and response process is a **simulation**, not a real emergency service system.
