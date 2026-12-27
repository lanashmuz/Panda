package Model;

// Represents a player with a name and selected color
public class Player {
	
	private String name;
	private String color;
	private boolean finishedGame = false;
	private final PandaAppearance appearance;

	// Creates a player with a name and color
	public Player(String name, String color) {
		this(name, color, PandaAppearance.DEFAULT);
	}

	public Player(String name, String color, PandaAppearance appearance) {
		this.name = name;
		this.color = color;
		this.appearance = java.util.Objects.requireNonNull(appearance);
	}

	public PandaAppearance getAppearance() {
		return appearance;
	}

	public String getName() {
		return name;
	}

	public String getColor() {
		return color;
	}

	@Override
	public String toString() {
		return "Player [name=" + name + ", color=" + color + "]";
	}

	public boolean hasFinishedGame() {
		return finishedGame;
	}

	public void setFinishedGame(boolean finishedGame) {
		this.finishedGame = finishedGame;
	}
}
