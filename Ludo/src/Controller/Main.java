package Controller;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.io.IOException;
import java.security.GeneralSecurityException;

import Model.EncryptedQuestionRepository;
import Model.QuestionBankFactory;
import View.ExitConfirmation;
import View.GameSetupFrame;
import View.StartScreenFrame;
import View.WindowManager;

public class Main {

	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> {
			StartScreenFrame startFrame = new StartScreenFrame();

			// Initialize one shared question repository.
			EncryptedQuestionRepository questionRepository;

			try {
				questionRepository = QuestionBankFactory.create();

			} catch (IOException | GeneralSecurityException | RuntimeException e) {

				System.err.println("Question bank initialization failed: " + e.getClass().getSimpleName());

				ExitConfirmation.showWarning(startFrame, "Question Repository Error",
						"Failed to initialize the question bank.\n"
								+ "Please check the encryption key and question bank files.");

				startFrame.dispose();
				return;
			}

			GameSetupFrame setupFrame = new GameSetupFrame();

			new GameController(setupFrame, questionRepository);

			startFrame.setOnStartNewGame(() -> WindowManager.switchTo(startFrame, setupFrame));

			setupFrame.setOnBackToStart(() -> WindowManager.switchTo(setupFrame, startFrame));

			installExitConfirmation(startFrame);
			installExitConfirmation(setupFrame);

			WindowManager.showMaximized(startFrame);
		});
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
}