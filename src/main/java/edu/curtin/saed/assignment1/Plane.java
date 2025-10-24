package edu.curtin.saed.assignment1;

public class Plane 
{
    private int planeID;

    private Object servicedMutex = new Object();
    private boolean beingServiced;

    public Plane(int planeID)
    {
        this.planeID = planeID;
        beingServiced = false;
    }

    public void service()
    {
        synchronized(servicedMutex)
        {
            beingServiced = true;
        }
    }

    public void finishService()
    {
        synchronized(servicedMutex)
        {
            beingServiced = false;
        }
    }

    public boolean isBeingServiced()
    {
        synchronized(servicedMutex)
        {
            return beingServiced;
        }
    }

    public int getID()
    {
        return planeID;
    }

}
