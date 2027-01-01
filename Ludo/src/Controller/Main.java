package Controller;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.NoSuchFileException;
import java.security.GeneralSecurityException;
import java.util.prefs.BackingStoreException;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import Model.AdminAuthenticationService;
import Model.AdminCredentialsFile;
import Model.EncryptedQuestionRepository;
import Model.QuestionBankFactory;
import View.AccessibilitySettings;
import View.ExitConfirmation;
import View.GameHistoryFrame;
import View.GameSetupFrame;
import View.StartScreenFrame;
import View.WindowManager;

public class Main {

	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> {
			// Reset accessibility settings on application startup.
			try {
			    new AccessibilitySettings(
			            false,
			            false,
			            false,
			            AccessibilitySettings.TextSize.STANDARD
			    ).save();
			} catch (BackingStoreException e) {
			    System.err.println("Could not reset accessibility settings.");
			}
			StartScreenFrame startFrame = new StartScreenFrame();
			AdminAuthenticationService authentication = loadAdminAuthentication();

			// Initialize one shared question repository.
			EncryptedQuestionRepository questionRepository;

			try {
				questionRepository = QuestionBankFactory.create(authentication);

			} catch (IOException | GeneralSecurityException | RuntimeException e) {

				System.err.println("Question bank initialization failed: " + e.getClass().getSimpleName());

				ExitConfirmation.showWarning(startFrame, "Question Repository Error", getQuestionBankErrorMessage(e));

				startFrame.dispose();
				return;
			}

			GameSetupFrame setupFrame = new GameSetupFrame();
			GameHistoryFrame historyFrame = new GameHistoryFrame(GameController.resolveHistoryPath());

			new GameController(setupFrame, questionRepository);
			
			AdminController adminController =
			        new AdminController(
			                startFrame,
			                questionRepository,
			                authentication);

			startFrame.setOnQuestionManager(
			        adminController::openQuestionManager);

			startFrame.setOnStartNewGame(() -> WindowManager.switchTo(startFrame, setupFrame));
			startFrame.setOnOpenGameHistory(() -> {
				historyFrame.refreshHistory();
				WindowManager.switchTo(startFrame, historyFrame);
			});

			setupFrame.setOnBackToStart(() -> WindowManager.switchTo(setupFrame, startFrame));
			historyFrame.setOnBackToMainMenu(() -> WindowManager.switchTo(historyFrame, startFrame));

			installExitConfirmation(startFrame);
			installExitConfirmation(setupFrame);
			installExitConfirmation(historyFrame);

			WindowManager.showMaximized(startFrame);
		});
	}

	// Returns a user-friendly message for question bank errors.
	private static String getQuestionBankErrorMessage(Exception e) {

		if (e instanceof NoSuchFileException) {
			return "A required question bank file is missing.\n" + "Check local-config/questions.key.";
		}

		if (e instanceof AccessDeniedException || e instanceof SecurityException) {
			return "Access to the question bank was denied.\n" + "Check file and folder permissions.";
		}

		if (e instanceof GeneralSecurityException) {
			return "The question bank could not be decrypted.\n" + "Check that the encryption key matches the bank.";
		}

		if (e instanceof IOException) {
			return "Failed to access the question bank files.\n" + "Check the encryption key and storage location.";
		}

		return "The question bank could not be loaded.\n" + "The stored data may be invalid.";
	}

	private static void installExitConfirmation(JFrame frame) {
		frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

		frame.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				if (ExitConfirmation.confirmExit(frame, false)) {
					System.exit(0);
				}
			}
		});
	}
	
	private static AdminAuthenticationService loadAdminAuthentication() {
	
	    try {
	
	        return AdminCredentialsFile.load();
	
	    } catch (IOException | IllegalArgumentException e) {
	
	        System.err.println(
	                "Administrator configuration is missing or invalid.");
	
	        return null;
	    }
	}

	
}