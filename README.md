# Panda – Ludo Game

A Java-based Ludo game developed as part of the Software Engineering course at the University of Haifa.

## System Requirements

- Java 25 (JDK)
- Eclipse IDE (for running and reviewing the source code)

## Running the Game

### Option 1 – Runnable JAR

1. Ensure that Java 25 is installed.
2. Open the `Ludo` directory containing `Panda.jar`.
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

The `local-config` and `data` directories must be located inside the `Ludo` directory, alongside `Panda.jar`.

The configuration files are excluded from version control for security reasons.

The encrypted question bank and game history are stored in the `data` directory.

## Project Structure

- `src/Model` – Game logic, data models and persistence.
- `src/View` – Graphical user interface and presentation components.
- `src/Controller` – Game flow and interaction coordination.
- `test` – Unit, integration, acceptance, regression and manual visual tests.
- `lib` – External libraries.
- `data` – Application data and persistent storage.
- `local-config` – Local security configuration.

## Running Tests

- Run individual JUnit test classes using Eclipse's JUnit runner.
- Run `Tests.AllTestsRunner` as a Java Application to execute the combined automated test suite, including JUnit, integration, acceptance and regression tests.
- Additional manual tests and visual previews are available in the `test` directory and can be executed individually as Java Applications.

Manual visual tests are intentionally excluded from the automated test suite because they require user interaction.

## AI Assistance

ChatGPT (OpenAI) was used during the development of this project to assist with code implementation, debugging, and documentation.