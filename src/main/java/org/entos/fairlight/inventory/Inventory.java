package org.entos.fairlight.inventory;

import org.entos.fairlight.world.data.WorldObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Player inventory system
 * Now supports weight- and volume-based capacity
 */
public class Inventory {
    private List<InventoryItem> items;
    private int maxSize; // Max number of items (legacy, for non-stackable items)
    private double maxWeight; // Max total weight
    private double maxVolume; // Max total volume
    
    private double currentWeight = 0.0;
    private double currentVolume = 0.0;
    
    public Inventory(int maxSize) {
        this(maxSize, Double.MAX_VALUE, Double.MAX_VALUE); // Legacy: unlimited weight/volume
    }
    
    public Inventory(int maxSize, double maxWeight, double maxVolume) {
        this.maxSize = maxSize;
        this.maxWeight = maxWeight;
        this.maxVolume = maxVolume;
        this.items = new ArrayList<>();
    }
    
    /**
     * Add item to inventory
     * Checks weight and volume capacity
     */
    public boolean addItem(WorldObject item) {
        // Check if item can be carried
        if (!item.canCarry(maxWeight - currentWeight, maxVolume - currentVolume)) {
            return false; // Not enough capacity
        }
        
        // Check if we have space for non-stackable items
        if (!isStackable(item) && items.size() >= maxSize) {
            return false; // Inventory full (slot-based)
        }
        
        // Add item
        items.add(new InventoryItem(item));
        currentWeight += item.getWeight();
        currentVolume += item.getVolume();
        item.collect();
        return true;
    }
    
    /**
     * Check if item is stackable (for future implementation)
     */
    private boolean isStackable(WorldObject item) {
        // TODO: Check item.stackable property
        return false;
    }
    
    public boolean removeItem(String itemId) {
        return items.removeIf(item -> {
            if (item.getId().equals(itemId)) {
                // Update weight and volume
                currentWeight -= item.getWeight();
                currentVolume -= item.getVolume();
                return true;
            }
            return false;
        });
    }
    
    public boolean hasItem(String itemId) {
        return items.stream().anyMatch(item -> item.getId().equals(itemId));
    }
    
    public List<InventoryItem> getItems() {
        return new ArrayList<>(items);
    }
    
    public int getSize() {
        return items.size();
    }
    
    public int getMaxSize() {
        return maxSize;
    }
    
    public double getMaxWeight() {
        return maxWeight;
    }
    
    public double getMaxVolume() {
        return maxVolume;
    }
    
    public double getCurrentWeight() {
        return currentWeight;
    }
    
    public double getCurrentVolume() {
        return currentVolume;
    }
    
    public double getAvailableWeight() {
        return maxWeight - currentWeight;
    }
    
    public double getAvailableVolume() {
        return maxVolume - currentVolume;
    }
    
    public static class InventoryItem {
        private String id;
        private String type;
        private String name;
        private double weight;
        private double volume;
        
        public InventoryItem(WorldObject obj) {
            this.id = obj.getId();
            this.type = obj.getType();
            this.name = obj.getType(); // Could be enhanced with proper names
            this.weight = obj.getWeight();
            this.volume = obj.getVolume();
        }
        
        public String getId() { return id; }
        public String getType() { return type; }
        public String getName() { return name; }
        public double getWeight() { return weight; }
        public double getVolume() { return volume; }
    }
}

