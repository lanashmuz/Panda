
# Panda – Ludo Game

A Java-based Ludo game developed as part of the Software Engineering course at the University of Haifa.

## System Requirements

- Java 25 (JDK)
- Eclipse IDE (for running and reviewing the source code)

## Running the Game

### Option 1 – Runnable JAR

1. Ensure that Java 25 is installed.
2. Open the folder containing `Panda.jar`.
3. Run the JAR file by double-clicking it or using:

   `java -jar Panda.jar`

### Option 2 – Eclipse IDE

1. Open Eclipse.
2. Select File → Import → General → Existing Projects into Workspace.
3. Select the `Ludo` project directory.
4. Ensure that Java 25 is configured.
5. Run `Controller.Main` as a Java Application.

## Required Configuration

The following configuration files must be available in the `local-config` directory:

- `questions.key` – Question bank encryption key.
- `admin.properties` – Administrator authentication configuration.

These files are excluded from version control for security reasons and are provided separately.

The encrypted question bank and game history are stored in the `data` directory.

## Project Structure

- `src/Model` – Game logic, data models and persistence.
- `src/View` – Graphical user interface and presentation components.
- `src/Controller` – Game flow and interaction coordination.
- `test` – Unit, integration, acceptance and regression tests.
- `lib` – External libraries.

## Running Tests

- Run JUnit test classes using Eclipse's JUnit runner.
- Run `Tests.AllTestsRunner` as a Java Application to execute the selected automated regression tests.
- Additional tests are available in the `test` directory and `src/View`.

## AI Assistance

ChatGPT (OpenAI) was used during the development of this project to assist with code implementation, debugging, and documentation.
