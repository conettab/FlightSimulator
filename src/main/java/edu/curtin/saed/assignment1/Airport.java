package edu.curtin.saed.assignment1;

import java.util.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService; 
import java.util.concurrent.Executors;

import javafx.application.Platform;
import javafx.scene.control.TextArea;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class Airport{
    // blocking queue of each plane waiting to take off
    // This is provided by the script given to us

    private BlockingQueue<Integer> requestQueue;
    private final int airportID;

    private double positionX;
    private double positionY;

    private TextArea textArea;

    private List<Plane> planes;

    private Object planeMutex = new Object();

    private ExecutorService threadPool;

    private Process flightRequestProcess;
    private static Thread getFlightThread;
    private Thread doFlightThread;

    private FlightManager manager;

    public Airport(int airportID, double positionX, double positionY, TextArea textArea)
    {
        manager = FlightManager.getInstance();
        requestQueue = new ArrayBlockingQueue<>(FlightManager.MAX_PLANES);
        this.airportID = airportID;
        this.positionX = positionX;
        this.positionY = positionY;
        planes = new ArrayList<>();
        threadPool = Executors.newFixedThreadPool(FlightManager.MAX_PLANES);
        this.textArea = textArea;
    }

    public void removePlane(Plane plane)
    {
        synchronized(planeMutex)
        {
            Platform.runLater(() -> {
                textArea.appendText("Plane: " + plane.getID() + " has left Airport: " + airportID + "\n");
            });
            planes.remove(plane);
        }
    }

    private void servicePlane(Plane plane)
    {
        manager.addServiced();
        threadPool.submit(() -> {
            Process servicePlaneProcess = null;
            try {
                servicePlaneProcess = Runtime.getRuntime().exec(
                    new String[]{"saed_plane_service.bat", String.valueOf(airportID), String.valueOf(plane.getID())});
                BufferedReader reader = new BufferedReader(servicePlaneProcess.inputReader());              
                while ((reader.readLine()) != null) {
                    // Check if the current thread is interrupted and exit the loop if it is
                    if (Thread.currentThread().isInterrupted()) {
                        throw new InterruptedException();
                    }    
                    Platform.runLater(() -> {
                        textArea.appendText("Plane: " + plane.getID() + " Was serviced at airport: " + airportID + "\n" );
                    });
                    manager.finishedService();
                    plane.finishService();
                }                    
            } catch (IOException e) {
                System.out.println("Servicing file is unreachable");
            } catch (InterruptedException e) {
                // Handle the interruption 
                Thread.currentThread().interrupt();
            } finally {
                if (servicePlaneProcess != null) {
                    servicePlaneProcess.destroy(); // Ensure the process is destroyed
                }
            }
        }); 
    }

    public void flightLanded(Plane plane)
    {
        plane.service();
        synchronized(planeMutex)
        {
            Platform.runLater(() -> {
                textArea.appendText("Plane: " + plane.getID() + " just landed at Airport: " + airportID + "\n");
            });
            planes.add(plane);
        }
        servicePlane(plane);
    }

    public Plane getNextPlane()
    {
        Plane retPlane = null;
        while(retPlane == null)
        {
            synchronized(planeMutex)
            {
                for(Plane plane : planes)
                {
                    if(!plane.isBeingServiced())
                    {
                        retPlane = plane;
                    }
                }
            }
        }
        return retPlane;
    }

    public void checkFlightQueue()
    {
        try
        {
            while(!Thread.currentThread().isInterrupted())
            {
                int nextIndex = requestQueue.take();
                Plane plane = getNextPlane();
                if(!Thread.currentThread().isInterrupted()) // Double check as getting the plane from getNextPlane() may have been blocked and in the time it waited the thread was interrupted
                {
                    manager.newFlight(plane, this, nextIndex);
                }
            }
        }catch(InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }
    }

    public void start()
    {
        try
        {
            flightRequestProcess = Runtime.getRuntime().exec(new String[]{"saed_flight_requests.bat", String.valueOf(FlightManager.AIRPORT_COUNT), String.valueOf(airportID)});
            Runnable initTask = () ->
            {
                flightRequestThread();
            };
            Runnable flightTask = () ->
            {
                checkFlightQueue();
            };
            getFlightThread = new Thread(initTask, "initThread");
            getFlightThread.start();
            doFlightThread = new Thread(flightTask, "flightTask");
            doFlightThread.start();
        }catch(IOException e){
            System.out.println(e.getStackTrace().toString());
        }
    }

    private void flightRequestThread()
    {
        try(BufferedReader reader = new BufferedReader(new InputStreamReader(flightRequestProcess.getInputStream())))
        {
            String line;
            while (flightRequestProcess.isAlive() && !Thread.currentThread().isInterrupted()) {
                line = reader.readLine();
                if(line != null)
                {
                    requestQueue.put(Integer.valueOf(line));
                }
            }
        }catch(InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }
        catch(IOException e)
        {
            System.out.println(e.getStackTrace().toString());
        }
        finally {
            flightRequestProcess.destroy(); // Ensure the process is destroyed when interrupted
        }
    }

    public double getPositionX()
    {
        return positionX;
    }
    
    public double getPositionY()
    {
        return positionY;
    }

    public void addPlane(Plane plane)
    {
        synchronized(planeMutex)
        {
            planes.add(plane);
        }
    }

    public int getID()
    {
        return airportID;
    }

    public void stop()
    {
        doFlightThread.interrupt();
        getFlightThread.interrupt();
        threadPool.shutdownNow();
        flightRequestProcess.destroy();
    }
}
