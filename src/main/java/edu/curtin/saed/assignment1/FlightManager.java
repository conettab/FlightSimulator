package edu.curtin.saed.assignment1;

import java.util.concurrent.ExecutorService; 
import java.util.concurrent.Executors;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.Random;

import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.text.Text; 

public class FlightManager {
    // singleton class
    // Airport communicates to this thread, and this class uses a thread pool to create a new flight, and run it
    // When flight finishes, the plane gets put in the destination airport

    private static FlightManager singleInstance = null;
    private Airport[] airportList; // Is never changed after the initialization

    private TextArea textArea;
    private Label statusText;
    private GridArea area = null;

    private Object numberOfPlanesMutex;
    private Object planesBeingServicedMutex;
    private Object completedTripsMutex;

    private int numberOfPlanes;
    private int planesBeingServiced;
    private int completedTrips;

    public static final int PLANES_PER_AIRPORT = 10;
    public static final double WIDTH = 10.0;
    public static final double HEIGHT = 10.0;
    public static final int AIRPORT_COUNT = 10;
    public static final double CELLS_PER_SECOND = 1.0;
    public static final int MAX_PLANES = AIRPORT_COUNT * PLANES_PER_AIRPORT; 

    private ExecutorService threadPool;

    private FlightManager()
    {

    }

    public static FlightManager getInstance()
    {
        synchronized(FlightManager.class)
        {
            if(singleInstance == null)
            {
                singleInstance = new FlightManager();
            }
        }
        return singleInstance;
    }

    public void newFlight(Plane plane, Airport origin, int destinationIndex)
    {
        Airport destination = airportList[destinationIndex];
        planeTally();
        origin.removePlane(plane);
        threadPool.submit(() -> {
            flightThread(plane, origin, destination);
        });
    }

    public void setupLabel(Label statusText)
    {
        this.statusText = statusText;
    }

    private void flightThread(Plane plane, Airport origin, Airport destination)
    {
        Flight flight = new Flight(origin);
        flight.setPosition(origin.getPositionX(), origin.getPositionY());
        GridAreaIcon flightIcon = new GridAreaIcon(
                                                flight.getPositionX(), 
                                                flight.getPositionY(), 
                                                0.0, 
                                                1.0, 
                                                App.class.getClassLoader().getResourceAsStream("plane.png"), 
                                                String.valueOf(plane.getID()));
        Platform.runLater(() -> 
        {
            area.getIcons().add(flightIcon);
        });
        try
        {
            while(flight.getPositionX() != destination.getPositionX() || flight.getPositionY() != destination.getPositionY())
            {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException();
                }
                Thread.sleep(100L);
                double[] newPosition = getNewCoords(flight.getPositionX(), flight.getPositionY(), destination.getPositionX(), destination.getPositionY());
                flight.setPosition(newPosition[0], newPosition[1]);
                flightIcon.setPosition(flight.getPositionX(), flight.getPositionY());
                flightIcon.setRotation(newPosition[2]);
                Platform.runLater(() -> 
                {
                    area.layoutChildren();
                });
            }
            Platform.runLater(() -> {
                area.getIcons().remove(flightIcon);
            });
            removePlaneTally();
            tripCompleted();
            destination.flightLanded(plane);
        }
        catch(InterruptedException e)
        {
            Thread.currentThread().interrupt(); 
        }
    }

    private double[] getNewCoords(double originPositionX, double originPositionY, double destinationPositionX, double destinationPositionY) {
        double xDifference = destinationPositionX - originPositionX;
        double yDifference = destinationPositionY - originPositionY;
    
        double[] finalCoords = new double[]{originPositionX, originPositionY, 0.0};
    
        if (round(Math.abs(xDifference), 1) > round(Math.abs(yDifference), 1)) {
            // Move horizontally
            finalCoords[0] += (Math.signum(xDifference) * CELLS_PER_SECOND) / 10.0;
        } else if (round(Math.abs(xDifference), 1) < round(Math.abs(yDifference), 1)) {
            // Move vertically
            finalCoords[1] += (Math.signum(yDifference) * CELLS_PER_SECOND) / 10.0;
        } else {
            // Move diagonally
            finalCoords[0] += (Math.signum(xDifference) * CELLS_PER_SECOND) / 10.0;
            finalCoords[1] += (Math.signum(yDifference) * CELLS_PER_SECOND) / 10.0;
        }
        double finalXDifference = finalCoords[0] - originPositionX;
        double finalYDifference = finalCoords[1] - originPositionY;
        double angleInRadians = Math.atan2(finalYDifference, finalXDifference);
        double angleInDegrees = Math.toDegrees(angleInRadians);

        // Normalize the angle to be between 0 and 360 degrees
        if (angleInDegrees < 0) {
            angleInDegrees += 360;
        }
        angleInDegrees = angleInDegrees + 90;

        finalCoords[2] = angleInDegrees;
        finalCoords[0] = round(finalCoords[0], 1);
        finalCoords[1] = round(finalCoords[1], 1);
        
        return finalCoords;
    }

    public void stop()
    {
        for(Airport e : airportList)
        {
            e.stop();
        }
        threadPool.shutdownNow();
    }

    public void setupTextBox(TextArea textArea)
    {
        this.textArea = textArea;
    }

    public void setupGrid(GridArea area)
    {
        if(this.area == null)
        {
            this.area = area;
        }
        else
        {
            System.out.println("area is already set");
        }
    }

    private void refreshText()
    {
        Platform.runLater(() -> 
        {
            statusText.setText("Flights: " + numberOfPlanes + " Planes being serviced: " + planesBeingServiced + " Total trips: " + completedTrips);
        });
    }

    public void planeTally()
    {
        synchronized(numberOfPlanesMutex)
        {
            numberOfPlanes++;
        }
        refreshText();
    }

    public void removePlaneTally()
    {
        synchronized(numberOfPlanesMutex)
        {
            numberOfPlanes--;
        }
        refreshText();
    }

    public void tripCompleted()
    {
        synchronized(completedTripsMutex)
        {
            completedTrips++;
        }
        refreshText();
    }

    public void addServiced()
    {
        synchronized(planesBeingServicedMutex)
        {
            planesBeingServiced++;
        }
        refreshText();
    }

    public void finishedService()
    {
        synchronized(planesBeingServicedMutex)
        {
            planesBeingServiced--;
        }
        refreshText();
    }

    public void initialize()
    {
        numberOfPlanesMutex = new Object();
        planesBeingServicedMutex = new Object();
        completedTripsMutex = new Object();
        airportList = null;
        planesBeingServiced = 0;
        numberOfPlanes = 0;
        completedTrips = 0;

        refreshText();
        
        Platform.runLater(() ->{
            textArea.clear();
        });
        threadPool = Executors.newFixedThreadPool(MAX_PLANES);
        airportList = new Airport[AIRPORT_COUNT];
        Random rand = new Random();
        for(int i = 0; i < AIRPORT_COUNT; i++)
        {
            boolean unique = false;
            double xCoord = 0.0;
            double yCoord = 0.0;
            while(!unique)
            {
                unique = true;
                xCoord = rand.nextInt((int)WIDTH);
                yCoord = rand.nextInt((int)HEIGHT);
                for(Airport x : airportList)
                {
                    if(x != null)
                    {
                        if(x.getPositionX() == xCoord && x.getPositionY() == yCoord)
                        {
                            unique = false;
                        }
                    }
                }
            }
            airportList[i] = new Airport(i, xCoord, yCoord, textArea);
            for(int j = 0; j < PLANES_PER_AIRPORT; j++)
            {
                airportList[i].addPlane(new Plane(Integer.parseInt(String.valueOf(i) + String.valueOf(j))));
            }
            airportList[i].start();
        }
        for(int i = 0; i < AIRPORT_COUNT; i++)
        {
            Airport airport = airportList[i];
            Platform.runLater(() ->{
                area.getIcons().add(new GridAreaIcon(
                airport.getPositionX(), 
                airport.getPositionY(), 
                0.0, 
                1.0, 
                App.class.getClassLoader().getResourceAsStream("airport.png"), 
                String.valueOf(airport.getID())));
            });
        }
    }

    private double round(double value, int places) {
        if (places < 0)
        {
            throw new IllegalArgumentException();
        }

        BigDecimal bd = new BigDecimal(Double.toString(value));
        bd = bd.setScale(places, RoundingMode.HALF_UP);
        return bd.doubleValue();
    }
}
