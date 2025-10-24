package edu.curtin.saed.assignment1;

public class Flight {
    private double positionX;
    private double positionY;

    public Flight(Airport origin)
    {
        positionX = origin.getPositionX();
        positionY = origin.getPositionY();
    }

    public double getPositionX()
    {
        return positionX;
    }

    public double getPositionY()
    {
        return positionY;
    }


    public void setPosition(double positionX, double positionY)
    {
        this.positionX = positionX;
        this.positionY = positionY;
    }
}
