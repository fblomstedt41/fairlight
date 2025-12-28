package org.entos.fairlight.world.systems;

import org.entos.fairlight.world.GameObject;
import org.entos.fairlight.world.Component;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;

/**
 * Component system for managing components on game objects.
 * 
 * This provides a basic component-based architecture where objects
 * can have multiple components that define their behavior.
 * 
 * Usage:
 *   ComponentSystem system = new ComponentSystem();
 *   system.addComponent(obj, new PositionComponent(...));
 *   system.updateAll(deltaTime);
 */
public class ComponentSystem {
    private Map<String, Map<String, Component>> objectComponents;
    
    public ComponentSystem() {
        this.objectComponents = new HashMap<>();
    }
    
    /**
     * Add a component to an object
     * @param objectId Object ID
     * @param component Component to add
     */
    public void addComponent(String objectId, Component component) {
        if (objectId == null || component == null) {
            return;
        }
        
        objectComponents.computeIfAbsent(objectId, k -> new HashMap<>())
                       .put(component.getComponentType(), component);
    }
    
    /**
     * Remove a component from an object
     * @param objectId Object ID
     * @param componentType Component type to remove
     */
    public void removeComponent(String objectId, String componentType) {
        if (objectId == null || componentType == null) {
            return;
        }
        
        Map<String, Component> components = objectComponents.get(objectId);
        if (components != null) {
            components.remove(componentType);
            if (components.isEmpty()) {
                objectComponents.remove(objectId);
            }
        }
    }
    
    /**
     * Get a component from an object
     * @param objectId Object ID
     * @param componentType Component type
     * @return Component or null if not found
     */
    @SuppressWarnings("unchecked")
    public <T extends Component> T getComponent(String objectId, String componentType) {
        if (objectId == null || componentType == null) {
            return null;
        }
        
        Map<String, Component> components = objectComponents.get(objectId);
        if (components == null) {
            return null;
        }
        
        return (T) components.get(componentType);
    }
    
    /**
     * Check if object has a component
     * @param objectId Object ID
     * @param componentType Component type
     * @return true if object has the component
     */
    public boolean hasComponent(String objectId, String componentType) {
        if (objectId == null || componentType == null) {
            return false;
        }
        
        Map<String, Component> components = objectComponents.get(objectId);
        return components != null && components.containsKey(componentType);
    }
    
    /**
     * Get all components for an object
     * @param objectId Object ID
     * @return List of components (empty if object has no components)
     */
    public List<Component> getComponents(String objectId) {
        if (objectId == null) {
            return new ArrayList<>();
        }
        
        Map<String, Component> components = objectComponents.get(objectId);
        if (components == null) {
            return new ArrayList<>();
        }
        
        return new ArrayList<>(components.values());
    }
    
    /**
     * Update all components for all objects
     * @param deltaTime Time since last update in seconds
     */
    public void updateAll(double deltaTime) {
        for (Map<String, Component> components : objectComponents.values()) {
            for (Component component : components.values()) {
                if (component.isActive()) {
                    component.update(deltaTime);
                }
            }
        }
    }
    
    /**
     * Update components for a specific object
     * @param objectId Object ID
     * @param deltaTime Time since last update in seconds
     */
    public void updateObject(String objectId, double deltaTime) {
        if (objectId == null) {
            return;
        }
        
        Map<String, Component> components = objectComponents.get(objectId);
        if (components == null) {
            return;
        }
        
        for (Component component : components.values()) {
            if (component.isActive()) {
                component.update(deltaTime);
            }
        }
    }
    
    /**
     * Remove all components for an object
     * @param objectId Object ID
     */
    public void removeObject(String objectId) {
        if (objectId != null) {
            objectComponents.remove(objectId);
        }
    }
    
    /**
     * Clear all components
     */
    public void clear() {
        objectComponents.clear();
    }
}

