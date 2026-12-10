package Controller;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import View.ExitConfirmation;
import View.GameHistoryFrame;
import View.GameSetupFrame;
import View.StartScreenFrame;
import View.WindowManager;

public class Main {

	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> {
			StartScreenFrame startFrame = new StartScreenFrame();
			GameSetupFrame setupFrame = new GameSetupFrame();
			GameHistoryFrame historyFrame = new GameHistoryFrame(GameController.resolveHistoryPath());

			new GameController(setupFrame);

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