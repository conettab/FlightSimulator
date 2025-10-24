package edu.curtin.saed.assignment1;

import java.util.Random;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;


/**
 * This is demonstration code intended for you to modify. Currently, it sets up a rudimentary
 * JavaFX GUI with the basic elements required for the assignment.
 *
 * (There is an equivalent Swing version of this, which you can use if you have trouble getting
 * JavaFX as a whole to work.)
 *
 * You will need to use the GridArea object, and create various GridAreaIcon objects, to represent
 * the on-screen map.
 *
 * Use the startBtn, endBtn, statusText and textArea objects for the other input/output required by
 * the assignment specification.
 *
 * Break this up into multiple methods and/or classes if it seems appropriate. Promote some of the
 * local variables to fields if needed.
 */
public class App extends Application
{
    public final static double WIDTH = 10.0;
    public final static double HEIGHT = 10.0;
    public static void main(String[] args)
    {
        launch();
    }

    @Override
    public void start(Stage stage)
    {
        // Set up the main "top-down" display area. This is an example only, and you should
        // change this to set it up as you require.

        GridArea area = new GridArea(WIDTH, HEIGHT);

        FlightManager flightManager = FlightManager.getInstance();

        // area.setGridLines(false); // If desired
        area.setStyle("-fx-background-color: #006000;");

        // Set up other key parts of the user interface. You'll also want to adjust this.

        var startBtn = new Button("Start");
        var endBtn = new Button("End");

        endBtn.setDisable(true);

        startBtn.setOnAction((event) ->
        {
            area.getIcons().clear();
            flightManager.initialize();
            startBtn.setDisable(true);
            endBtn.setDisable(false);
        });
        endBtn.setOnAction((event) ->
        {
            flightManager.stop();
            startBtn.setDisable(false);
            endBtn.setDisable(true);
        });

        var statusText = new Label("");
        var textArea = new TextArea();
        //textArea.appendText("Sidebar\n");
        //textArea.appendText("Text\n");


        // Below is basically just the GUI "plumbing" (connecting things together).

        var toolbar = new ToolBar();
        toolbar.getItems().addAll(startBtn, endBtn, new Separator(), statusText);

        var splitPane = new SplitPane();
        splitPane.getItems().addAll(area, textArea);
        splitPane.setDividerPositions(0.75);

        stage.setTitle("Air Traffic Simulator");
        var contentPane = new BorderPane();
        contentPane.setTop(toolbar);
        contentPane.setCenter(splitPane);

        
        flightManager.setupGrid(area);
        flightManager.setupTextBox(textArea);
        flightManager.setupLabel(statusText);

        stage.setOnCloseRequest((event) ->
        {
            flightManager.stop();
        });

        var scene = new Scene(contentPane, 1200, 1000);
        stage.setScene(scene);
        stage.show();

    }
}

