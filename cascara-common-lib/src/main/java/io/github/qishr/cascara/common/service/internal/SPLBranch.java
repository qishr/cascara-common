// # License & Terms
//
// This file is part of **Cascara**.
//
// **Cascara** is free software: you can redistribute it and/or modify
// it under the terms of the GNU General Public License as published by
// the Free Software Foundation, either version 3 of the License, or
// (at your option) any later version.
//
// This program is distributed in the hope that it will be useful,
// but WITHOUT ANY WARRANTY; without even the implied warranty of
// MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
// GNU General Public License for more details.
//
// You should have received a copy of the GNU General Public License
// along with this program. If not, see <https://www.gnu.org/licenses/>.
//
// ---
//
// ## Special Runtime Exception
//
// As a special exception, the copyright holders of this library give you
// permission to link this library with independent modules to produce an
// executable, regardless of the license terms of these independent modules,
// and to copy and distribute the resulting executable under terms of your
// choice, provided that you also meet, for each linked independent module,
// the terms and conditions of the license of that module.
//
// An independent module is a module which is not derived from or based on
// this library. If you modify this library, you may extend this exception
// to your version of the library, but you are not obligated to do so. If
// you do not wish to do so, delete this exception statement from your
// version.

package io.github.qishr.cascara.common.service.internal;

import java.io.IOException;
import java.io.InputStream;
import java.lang.module.Configuration;
import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleFinder;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.ServiceConfigurationError;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;

import io.github.qishr.cascara.common.annotation.NoAutoRegistration;
import io.github.qishr.cascara.common.annotation.NonNull;
import io.github.qishr.cascara.common.annotation.Nullable;
import io.github.qishr.cascara.common.annotation.Priority;
import io.github.qishr.cascara.common.annotation.SingletonInitializer;
import io.github.qishr.cascara.common.diagnostic.message.DiagnosticMessage;
import io.github.qishr.cascara.common.diagnostic.message.GenericMessage;
import io.github.qishr.cascara.common.diagnostic.report.Reporter;
import io.github.qishr.cascara.common.exception.UnexpectedNullValueException;
import io.github.qishr.cascara.common.exception.UnimplementedMethodException;
import io.github.qishr.cascara.common.property.Properties;
import io.github.qishr.cascara.common.security.exception.SignatureException;
import io.github.qishr.cascara.common.security.policy.SignaturePolicy;
import io.github.qishr.cascara.common.security.policy.SignatureStatus;
import io.github.qishr.cascara.common.semver.SemVer;
import io.github.qishr.cascara.common.service.ContentTypeProvider;
import io.github.qishr.cascara.common.service.SPL;
import io.github.qishr.cascara.common.service.ServiceException;
import io.github.qishr.cascara.common.service.ServiceMessage;
import io.github.qishr.cascara.common.service.ServiceMetadata;
import io.github.qishr.cascara.common.service.ServiceProvider;
import io.github.qishr.cascara.common.service.SplConfig;
import io.github.qishr.cascara.common.trackable.TrackableList;
import io.github.qishr.cascara.common.util.Cascara;
import io.github.qishr.cascara.common.util.ClassHierarchy;
import io.github.qishr.cascara.common.util.Classes;
import io.github.qishr.cascara.common.util.ContentType;
import io.github.qishr.cascara.common.util.JarFile;
import io.github.qishr.cascara.common.util.JarManifest;
import io.github.qishr.cascara.common.util.ModulePath;
import io.github.qishr.cascara.common.util.ModulePath.DiscoveredModule;
import io.github.qishr.cascara.common.util.OperatingSystem;
import io.github.qishr.cascara.common.util.ReflectionUtils;

public class SPLBranch implements SPL {
    protected static final Reporter REPORTER = Reporter.forClass(SPL.class);

    protected static SPLRoot rootLayer;

    protected static SplConfig config = SplConfig.get();

    // TODO: Remove this
    protected boolean ownsReporter = false;

    protected String name;
    protected boolean isPublic;
    protected ModulePath modulePath;
    protected ModuleLayer moduleLayer;
    protected SPLBranch parent;

    protected Set<Path> jarPaths = new HashSet<>();
    protected Map<String,SPLBranch> namedChildren = new HashMap<>();

    protected List<ServiceMetadata> orderedProviders = new ArrayList<>();

    protected Map<String,ServiceMetadata> providersByFqcn = new HashMap<>();
    protected Map<String,ServiceMetadata> servicesByFqcn = new HashMap<>();
    protected Map<Class<ServiceProvider>, Set<ServiceMetadata>> providersByServiceType = new HashMap<>();

    protected final Map<String, Object> singletonCache = new ConcurrentHashMap<>();

    Set<SPLBranch> visibleLayers = new HashSet<>();
    final TrackableList<ServiceMetadata> visibleProviders = new TrackableList<>();
    private final TrackableList<ServiceMetadata> declaredProviders = new TrackableList<>();

    protected TrackableList<String> modules = new TrackableList<>();

    protected SPLBranch() { }

    //
    // Trackable Lists
    //

    @Override
    public TrackableList<String> getModules() {
        ensureBooted();
        return modules;
    }

    @Override
    public TrackableList<ServiceMetadata> getDeclaredProviders() {
        ensureBooted();
        return declaredProviders;
    }

    @Override
    public TrackableList<ServiceMetadata> getVisibleProviders() {
        ensureBooted();
        return visibleProviders;
    }

    //
    // Hierarchy and Metadata
    //

    @Override
    public String getName() { return name; }

    @Override
    public boolean isPublic() { return isPublic; }

    @Override
    public SPLBranch create(String name) {
        return createInternal(name, true);
    }

    @Override
    public SPLBranch createPrivate(String name) {
        return createInternal(name, false);
    }

    @Override
    public void remove(String name) {
        SPLBranch layerToRemove = namedChildren.get(name);
        if (layerToRemove == null) {
            return;
        }
        removeInternal(layerToRemove);
        SPLUtils.recomputeAllVisibleProviders(rootLayer);
        ClassHierarchy.invalidate();
    }

    @Override
    public void remove() {
        if (this.parent == null) {
            throw new ServiceException(ServiceMessage.CANNOT_REMOVE_ROOT);
        }
        this.parent.remove(name);
    }

    @Override
    public SPL getParent() { return parent; }

    @Override
    public List<SPL> getChildren() {
        return namedChildren.values().stream().map(layer -> {
            return (SPL)layer;
        }).toList();
    }

    @Override
    public SPL getChild(String name) { return namedChildren.get(name); }

    @Override
    public boolean hasChild(String name) { return namedChildren.containsKey(name); }

    public Set<SPLBranch> ancestors() {
        Set<SPLBranch> ancestors = new HashSet<>();
        SPLBranch ancestor = this.parent;
        while (ancestor != null) {
            ancestors.add(ancestor);
            ancestor = ancestor.parent;
        }
        return ancestors;
    }

    public Set<SPLBranch> publicSiblings() {
        Set<SPLBranch> siblings = new HashSet<>();
        if (parent != null) {
            for (SPLBranch sibling : parent.namedChildren.values()) {
                if (sibling != this && sibling.isPublic) {
                    siblings.add(sibling);
                }
            }
        }
        return siblings;
    }

    public Set<SPLBranch> publicDescendants() {
        Set<SPLBranch> collected = new HashSet<>();
        collectPublicDescendants(this, collected);
        return collected;
    }

    //
    // Find in All Layers
    //

    /// Returns a list of all known service types.
    @Override
    public Set<Class<ServiceProvider>> findServiceTypes() {
        ensureBooted();
        Set<Class<ServiceProvider>> found = new HashSet<>();
        found.addAll(getServiceTypes());
        for (SPLBranch layer : namedChildren.values()) {
            found.addAll(layer.findServiceTypes());
        }
        return found;
    }

    @Override
    public Set<ServiceMetadata> findServices() {
        ensureBooted();
        Set<ServiceMetadata> found = new HashSet<>();
        found.addAll(getServices());
        for (SPLBranch layer : namedChildren.values()) {
            found.addAll(layer.findServices());
        }
        return found;
    }

    /// Retrieves metadata of the nearest known provider of the specified service type.
    @Override
    public ServiceMetadata findProvider(Class<? extends ServiceProvider> serviceType) {
        ensureBooted();
        List<ServiceMetadata> all = internalFindAllProviders(serviceType, null, null);
        ServiceMetadata highestPriorityProvider = getHighestPriority(all);
        reportResolved(serviceType, null, highestPriorityProvider);
        return highestPriorityProvider;
    }

    /// Retrieves metadata of the nearest known provider whose capabilities satisfy the given predicate.
    @Override
    public ServiceMetadata findProvider(Class<? extends ServiceProvider> serviceType, Predicate<ServiceMetadata> capabilityPredicate) {
        ensureBooted();
        List<ServiceMetadata> all = internalFindAllProviders(serviceType, capabilityPredicate, null);
        ServiceMetadata highestPriorityProvider = getHighestPriority(all);
        reportResolved(serviceType, capabilityPredicate, highestPriorityProvider);
        return highestPriorityProvider;
    }

    /// Retrieves metadata of all known providers of the specified service type.
    @Override
    public List<ServiceMetadata> findAllProviders(Class<? extends ServiceProvider> serviceType) {
        ensureBooted();
        return internalFindAllProviders(serviceType, null, null);
    }

    /// Retrieves metadata of all known providers whose capabilities satisfy the given predicate.
    @Override
    public List<ServiceMetadata> findAllProviders(Class<? extends ServiceProvider> serviceType, Predicate<ServiceMetadata> capabilityPredicate) {
        ensureBooted();
        return internalFindAllProviders(serviceType, capabilityPredicate, null);
    }

    //
    // Get from Specific Layer
    //

    @Override
    public boolean hasProvider(String name) {
        ensureBooted();
        return providersByFqcn.containsKey(name);
    }

    /// Retrieves metadata of the specified provider if it exists in this layer, otherwise `null` is returne.
    @Nullable
    @Override
    public ServiceMetadata getProvider(String providerName) {
        ensureBooted();
        return providersByFqcn.get(providerName);
    }

    /// Retrieves metadata of providers in this layer.
    @Override
    public List<ServiceMetadata> getProviders() {
        ensureBooted();
        return providersByFqcn.values().stream().toList();
    }

    /// Retrieves metadata of providers of the specified service type in this layer.
    @Override
    public List<ServiceMetadata> getProviders(Class<? extends ServiceProvider> serviceType) {
        ensureBooted();
        List<ServiceMetadata> found = new ArrayList<>();
        if (providersByServiceType.get(serviceType) != null) {
            for (ServiceMetadata provider : orderedProviders) {
                if (serviceType.isAssignableFrom(provider.getType())) {
                    reportFound(serviceType, provider);
                    found.add(provider);
                }
            }
        }
        return found;
    }

    /// Retrieves metadata of providers in this layer whose capabilities satisfy the given predicate.
    @Override
    public List<ServiceMetadata> getProviders(Class<? extends ServiceProvider> serviceType, Predicate<ServiceMetadata> capabilityPredicate) {
        ensureBooted();
        List<ServiceMetadata> found = new ArrayList<>();
        if (providersByServiceType.get(serviceType) != null) {
            for (ServiceMetadata provider : orderedProviders) {
                if (serviceType.isAssignableFrom(provider.getType())) {
                    if (capabilityPredicate.test(provider)) {
                        found.add(provider);
                        reportFound(serviceType, provider);
                    }
                }
            }
        }
        return found;
    }

    //
    // Neo-singletons
    //

    @SuppressWarnings({ "unchecked", "null" })
    @NonNull
    public <T> T getOrCreateSingleton(ServiceMetadata meta, Supplier<T> factory) {
        ensureBooted();
        // Fast-path read (no locking)
        String singletonClassName = meta.getTypeName();
        Object existing = singletonCache.get(singletonClassName);
        if (existing != null) {
            return (T) existing;
        }

        // Synchronize on the metadata instance to initialize atomically per service
        synchronized (meta) {
            existing = singletonCache.get(singletonClassName);
            if (existing != null) {
                return (T) existing;
            }
            T instance = factory.get();

            // Order matters here. Singleton should not be in the cache unless it's initialized.
            initializeSingleton(instance);
            singletonCache.put(singletonClassName, instance);
            return instance;
        }
    }

    public static void initializeSingleton(Object instance) {
        if (instance == null) return;
        ensureBooted();
        Class<?> clazz = instance.getClass();
        for (Method method : clazz.getDeclaredMethods()) {
            if (method.isAnnotationPresent(SingletonInitializer.class)) {
                String classAndMethod = clazz.getName() + "." + method.getName();
                if (method.getParameterCount() > 0) {
                    throw new ServiceException(
                        ServiceMessage.INVALID_SINGLETON_INITIALIZER,
                        classAndMethod, "Method must take zero arguments"
                    );
                }
                try {
                    REPORTER.trace("Invoking " + classAndMethod);
                    method.setAccessible(true);
                    method.invoke(instance);
                    REPORTER.trace("Finished " + classAndMethod);
                } catch (Throwable t) {
                    DiagnosticMessage message = DiagnosticMessage.forException(t);
                    if (message == null) {
                        throw new ServiceException(
                            t,
                            GenericMessage.ERROR,
                            t.getMessage() + ": " + clazz.getSimpleName() + "." + method.getName()
                        );
                    } else {
                        throw new ServiceException(
                            t,
                            message,
                            clazz.getSimpleName() + "." + method.getName()
                        );
                    }
                }
                break;
            }
        }
    }

    public void removeSingleton(ServiceMetadata meta) {
        singletonCache.remove(meta.getTypeName());
    }

    //
    // Provider Registration in Specific Layer
    //

    @Override
    public void registerClass(Class<?> type) {
        ensureBooted();
        if (type == null) {
            throw new UnexpectedNullValueException("type");
        }
        if (!ServiceProvider.class.isAssignableFrom(type)) {
            throw new ServiceException(ServiceMessage.NOT_A_SERVICE_PROVIDER, type.getName());
        }
        if (config.isVerifyEnabled()) {
            verifySignature(type);
        }
        registerClassInternal(type);
        SPLUtils.recomputeAllVisibleProviders(rootLayer);
    }

    @Override
    public void registerJar(Path jarPath) {
        ensureBooted();
        String moduleName;
        JarManifest manifest;
        Set<String> classes;

        boolean verify = config.isVerifyEnabled();

        try (JarFile jar = JarFile.open(jarPath, verify)) {
            moduleName = jar.getModuleName();
            if (moduleName == null || moduleName.isEmpty()) {
                throw new ServiceException(ServiceMessage.NON_MODULAR_JAR, jarPath);
            }
            if (verify) {
                verifySignature(jar);
            }

            manifest = jar.getManifest();

            SemVer moduleBuildCascaraVersion = new SemVer(manifest.getString("Cascara-Version", "0.0.0"));
            SemVer moduleMinCascaraVersion = new SemVer(manifest.getString("Min-Cascara-Version", moduleBuildCascaraVersion.toString()));
            verifyModuleVersionCompatibility(moduleName, moduleBuildCascaraVersion, moduleMinCascaraVersion);

            REPORTER.debug("Discovering providers in \"%s\"", jarPath);

            jarPaths.add(jarPath);

            // TODO: Is this needed?
            modulePath = new ModulePath(jarPaths);

            // 1. Create a finder for modules in this layer
            Path[] jarPathsArray = jarPaths.toArray(new Path[]{});
            ModuleFinder finder = ModuleFinder.of(jarPathsArray);

            // 2. Resolve the module(s) found against the current boot layer
            Set<String> roots = finder.findAll().stream()
                    .map(m -> m.descriptor().name())
                    .collect(Collectors.toSet());

            ModuleLayer parent = ModuleLayer.boot(); // TODO: Should this not be the parent SPL's module layer?
            Configuration cf = parent.configuration().resolve(finder, ModuleFinder.of(), roots);

            // 3. (re-)create the layer.
            ClassLoader loader = ClassLoader.getSystemClassLoader();
            moduleLayer = parent.defineModulesWithManyLoaders(cf, loader);

            DiscoveredModule dm = Classes.register(moduleLayer, jar);

            if (dm == null) {
                return;
            }

            registerProviders(dm, verify);

            addModuleToMap(moduleName);
            SPLUtils.recomputeAllVisibleProviders(rootLayer);

            // TODO: This should be part of `Classes`
            ClassHierarchy.invalidate();

        } catch(IOException | SecurityException e) {
            throw new ServiceException(e, ServiceMessage.FAILED_TO_READ_JAR, jarPath, e.getMessage());
        }
    }

    //
    // Layer Hierarchy
    //

    private SPLBranch createInternal(String name, boolean isPublic) {
        if (name == null) {
            throw new UnexpectedNullValueException("name");
        }
        ensureBooted();
        // TODO: Ensure name is unique, thread safety
        SPLBranch layer = new SPLBranch();
        layer.parent = this;
        layer.isPublic = isPublic;
        layer.name = name;
        namedChildren.put(name, layer);
        SPLUtils.recomputeAllVisibleProviders(rootLayer);
        return layer;
    }

    /// Recursively removes a child layer and all descendant layers.
    private void removeInternal(SPLBranch layerToRemove) {
        for (SPLBranch childLayer : layerToRemove.namedChildren.values()) {
            removeInternal(childLayer);
        }
        layerToRemove.delete();
        namedChildren.remove(layerToRemove.getName());
    }

    /// Removes everything allocated in this layer
    private void delete() {
        List<String> modulesCopy = new ArrayList<>(modules);
        for (String moduleName : modulesCopy) {
            removeModuleFromMap(moduleName);

            // TODO: Only do this when it's the last instance of a module
            // in all service provider layers
            Classes.unregisterModule(moduleName);
        }
    }

    private void collectPublicDescendants(SPLBranch layer, Set<SPLBranch> collected) {
        for (SPLBranch descendant : layer.namedChildren.values()) {
            if (descendant.isPublic) {
                collected.add(descendant);
                collectPublicDescendants(descendant, collected);
            }
        }
    }

    //
    // Discovery
    //

    private static void ensureBooted() {
        while (!SPLRoot.hasBooted.get()) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException ignore) {
            }
        }
    }

    protected void registerProviders(DiscoveredModule dm, boolean isAutoRegistration) {
        Module module = dm.getName() == null
            ? null
            : moduleLayer.findModule(dm.getName()).orElse(null);

        Path jarPath = dm.getJarPath();



        // if (dm.getProviders() == null) {
        //     System.out.println("Debug: no providers in " + dm.getName());
        //     return;
        // }

        // TODO: Swapping these breaks tests, so getProviders must not being doing what it should
        for (String className : dm.getClasses()) {
        // for (String className : dm.getProviders()) {



            if (!isRegistered(className)) {
                try {
                    Class<?> clazz = Classes.classForName(className);

                    // MUST verify class is a concrete ServiceProvider implementation
                    if (clazz != null
                            && ServiceProvider.class.isAssignableFrom(clazz)
                            && !clazz.isInterface()
                            && !java.lang.reflect.Modifier.isAbstract(clazz.getModifiers())) {

                        @SuppressWarnings("unchecked")
                        Class<? extends ServiceProvider> providerClass = (Class<? extends ServiceProvider>) clazz;

                        ServiceProvider providerInstance = SPLUtils.instantiate(providerClass);
                        registerProvider(providerInstance, jarPath, true);
                    }

                } catch (NoClassDefFoundError e) {
                    if (isAutoRegistration) {
                        REPORTER.trace("Class not found: " + className);
                    } else {
                        registrationFailure("Class not found: " + className, jarPath, e, isAutoRegistration);
                    }
                } catch (ServiceException e) {
                    if (isAutoRegistration) {
                        REPORTER.debug("ServiceException while loading class " + className + ": " + e.getMessage());
                    } else {
                        registrationFailure("ServiceException while loading class " + className, jarPath, e, isAutoRegistration);
                    }
                // } catch (InstantiationException e) {
                } catch (AbstractMethodError | ServiceConfigurationError e) {
                    registrationFailure("Incompatible module.", jarPath, e, isAutoRegistration);
                } catch (Exception e) {
                    REPORTER.debug(e.getClass().getSimpleName() + " while loading " + className + ": " + e.getMessage());
                    registrationFailure("Failed to instantiate candidate provider " + className + ".", jarPath, e, true);
                }
            }
        }
    }

    protected static void verifySignature(Class<?> cls) {
        SignaturePolicy policy = SPLRoot.getSignaturePolicy();

        if (policy == null) {
            return;
        }

        SignatureStatus status = policy.evaluate(cls);

        if (status != SignatureStatus.VALID) {
            throw new SignatureException(
                status,
                ServiceMessage.VERIFICATION_FAILED,
                status,
                cls
            );
        }
    }

    protected static void verifySignature(JarFile jar) throws IOException {

        List<ZipEntry> entries = jar.getEntries();
        for (ZipEntry entry : entries) {
            try (InputStream in = jar.getInputStream(entry)) {
            }
        }

        SignaturePolicy policy = SPLRoot.getSignaturePolicy();

        if (policy == null) {
            return;
        }

        SignatureStatus status = policy.evaluate(jar);

        if (status != SignatureStatus.VALID) {
            throw new SignatureException(
                status,
                ServiceMessage.VERIFICATION_FAILED,
                status,
                jar.getPath()
            );
        }
    }

    //
    //
    //

    private void verifyModuleVersionCompatibility(String moduleName, SemVer moduleBuildCascaraVersion, SemVer moduleMinCascaraVersion) {
        SemVer activeCascaraVersion = Cascara.get().getVersion();

        boolean hasMinVersion = !"0.0.0".equals(moduleMinCascaraVersion.toString());
        boolean hasBuildVersion = !"0.0.0".equals(moduleBuildCascaraVersion.toString());

        if (
            (hasMinVersion && (
                activeCascaraVersion.isLowerThan(moduleMinCascaraVersion) ||
                activeCascaraVersion.getMajor() != moduleMinCascaraVersion.getMajor()
            )) ||
            (hasBuildVersion && activeCascaraVersion.getMajor() != moduleBuildCascaraVersion.getMajor())
        ) {
            throw new ServiceException(
                ServiceMessage.INCOMPATIBLE_MODULE_VERSION,
                moduleName, moduleMinCascaraVersion, activeCascaraVersion
            );
        }
    }

    /// Adds a module to the root layer's `moduleToLayers` map and updates
    /// the `modules` `TrackableList`
    private void addModuleToMap(String moduleName) {
        Set<SPL> layers = rootLayer.moduleToLayers.get(moduleName);
        if (layers == null) {
            layers = new HashSet<>();
            rootLayer.moduleToLayers.put(moduleName, layers);
        }
        layers.add(this);
        if (!modules.contains(moduleName)) {
            modules.add(moduleName);
        }
    }

    /// Removes a module from the root layer's `moduleToLayers` map and updates
    /// the `modules` `TrackableList`
    private void removeModuleFromMap(String moduleName) {
        Set<SPL> layers = rootLayer.moduleToLayers.get(moduleName);
        if (layers != null) {
            layers.remove(this);
            if (layers.isEmpty()) {
                rootLayer.moduleToLayers.remove(moduleName);
            }
        }
        modules.remove(moduleName);
    }

    //
    // Registration
    //

    private boolean isRegistered(String providerFqcn) {
        return rootLayer.bootProviders.contains(providerFqcn) || providersByFqcn.containsKey(providerFqcn);
    }

    private boolean noAutoRegistration(Class<?> clazz) {
        return clazz.isAnnotationPresent(NoAutoRegistration.class);
    }

    private void registerClassInternal(Class<?> providerClass) {
        String providerFqcn = providerClass.getName();
        if (!isRegistered(providerFqcn)) {
            ServiceProvider instance = (ServiceProvider) SPLUtils.instantiate(providerClass);
            Path jarPath = modulePath != null ? modulePath.getPathForModule(providerClass.getModule().getName()) : null;
            registerProvider(instance, jarPath, false);
            if (SPLRoot.isBooting.get()) {
                rootLayer.bootProviders.add(providerFqcn);
            }
        }
    }

    private void registerProvider(ServiceProvider instance, Path jarPath, boolean isAutoRegistration) {
        try {
            Class<? extends ServiceProvider> providerClass = instance.getClass();
            if (isAutoRegistration && noAutoRegistration(providerClass)) {
                REPORTER.trace("  Not auto-registering %s", instance.getClass().getName());
                return;
            }

            List<Class<ServiceProvider>> interfaceHierarchy = new ArrayList<>();
            if (collectCascaraModuleInterfaces(providerClass, interfaceHierarchy)) {

                for (Class<ServiceProvider> serviceInterface : interfaceHierarchy) {
                    if (noAutoRegistration(serviceInterface.getClass())) {
                        REPORTER.trace("  Not auto-registering %s", instance.getClass().getName());
                        return;
                    }
                }

                Properties providerProperties = getProviderProperties(instance, jarPath);

                try {
                    OperatingSystem requiredOS = providerProperties.get(OperatingSystem.class, ProviderProperty.OPERATING_SYSTEM);
                    if (requiredOS != null && requiredOS != OperatingSystem.get()) {
                        REPORTER.trace("  Not auto-registering %s", instance.getClass().getName());
                        return;
                    }
                    // TODO: Should expcetion be ignored or error?
                } catch (Exception ignored) {}

                REPORTER.trace("  Registering %s", instance.getClass().getName());

                // Experimental:
                // Store the rich ContentTypes that services support
                // We probably want services to spply an array/list of content types
                ContentType contentType = null;
                if (instance instanceof ContentTypeProvider ctp) {
                    try {
                        // TODO: Any methods called of the provider should have try/catch
                        contentType = ctp.getContentType();
                        if (contentType != null) {
                            rootLayer.storeContentType(contentType);
                        }
                    } catch(Exception e){}
                }

                boolean isSingleton = false;
                List<Method> methods = ReflectionUtils.getAllMethods(providerClass);
                for (Method method : methods) {
                    if (method.isAnnotationPresent(SingletonInitializer.class)) {
                        isSingleton = true;
                    }
                }

                Priority annotation = providerClass.getAnnotation(Priority.class);
                int priority =  annotation != null ? annotation.value() : 0; // Default priority is 0

                ServiceMetadata provider = new ServiceMetadata(this, providerClass, providerProperties, contentType, isSingleton, priority);

                orderedProviders.add(provider);
                providersByFqcn.put(providerClass.getName(), provider);

                for (Class<ServiceProvider> serviceInterface : interfaceHierarchy) {

                    ServiceMetadata service = new ServiceMetadata(this, serviceInterface, getServiceProperties(serviceInterface), null, false, 0);
                    servicesByFqcn.put(serviceInterface.getName(), service);

                    Set<ServiceMetadata> providers = providersByServiceType.get(serviceInterface);
                    if (providers == null) {
                        providers = new HashSet<>();
                        providersByServiceType.put(serviceInterface, providers);
                    }
                    providers.add(provider);
                }

                // if (contentType == null) {
                    REPORTER.debug("  Registered " + providerClass.getName());
                // } else {
                //     REPORTER.debug("  Registered " + providerClass.getName() + " with content types:");
                //     for (String type : contentType.getMimeTypes()) {
                //         REPORTER.debug("    " + type);
                //     }
                // }

                declaredProviders.add(provider);
            }
        } catch(AbstractMethodError | ServiceConfigurationError e) {
            registrationFailure("Incompatible module: " + instance.getClass().getSimpleName() + ".", jarPath, e, isAutoRegistration);
        }
    }

    private Properties getServiceProperties(Class<ServiceProvider> serviceInterface) {
        Properties properties = new Properties();
        setModuleProperties(properties, serviceInterface);
        properties.set(ProviderProperty.SERVICE_NAME, serviceInterface.getSimpleName());
        return properties;
    }

    private Properties getProviderProperties(ServiceProvider provider, Path jarPath) {
        Properties properties = new Properties();
        setModuleProperties(properties, provider.getClass());
        if (jarPath != null) {
            properties.set(ProviderProperty.JAR_PATH.asString(), jarPath.toString());
        }
        properties.set(ProviderProperty.PROVIDER_NAME, provider.getClass().getSimpleName());
        Properties declaredCapabilities = null;
        try {
            declaredCapabilities = provider.getServiceProperties();
        } catch (Throwable t) {

            // TODO: Remove this
            System.err.println(t.getMessage());

        }
        if (declaredCapabilities != null) {
            properties.addAll(declaredCapabilities);
        }
        return properties;
    }

    private void setModuleProperties(Properties properties, Class<?> type) {
        Module module = type.getModule();
        properties.set(ProviderProperty.MODULE_NAME, module.getName());
        ModuleDescriptor descriptor = module.getDescriptor();
        if (descriptor != null) {
            descriptor.rawVersion().ifPresent(moduleVersion -> {
                properties.set(ProviderProperty.MODULE_VERSION, moduleVersion);
            });
        }
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private boolean collectCascaraModuleInterfaces(Class<?> type, List<Class<ServiceProvider>> collected) {
        if (type.equals(ServiceProvider.class)) {
            return true;
        }

        // Check all interfaces
        boolean found = false;
        List<Class<?>> interfaces = List.of(type.getInterfaces());
        for (Class<?> interfaceType : interfaces) {
            if (ServiceProvider.class.isAssignableFrom(interfaceType)) {
                if (collectCascaraModuleInterfaces(interfaceType, collected)) {
                    collected.add((Class)interfaceType);
                    found = true;
                }
            }
        }

        // Check the superclass, if any
        Class<?> superClass = type.getSuperclass();
        if (superClass != null) {
            if (ServiceProvider.class.isAssignableFrom(superClass)) {
                if (collectCascaraModuleInterfaces(superClass, collected)) {
                    found = true;
                }
            }
        }

        return found;
    }

    private void registrationFailure(String message, Path location, Throwable t, boolean isAutoRegistration) {
        String logMessage = message;
        if (location != null) {
            logMessage = logMessage + " " + location;
        }

        // if (message.contains("GlobalReporterTestTask")) {
        //     // Thread.dumpStack();
        //     // if (t instanceof Exception e) {
        //     //     System.err.println(e.getClass());
        //     //     System.err.println(e.getMessage());
        //     //     e.printStackTrace();
        //     //     if (e.getCause() instanceof Exception e2) {
        //     //         e2.printStackTrace();
        //     //     }
        //     // }
        //     REPORTER.error(t, GenericMessage.ERROR, logMessage);
        // }

        // TODO: Better reporting
        // if (t != null) {
        //     logMessage = logMessage + " " + t.getMessage();
        // }
        if (isAutoRegistration) {
            REPORTER.warn(GenericMessage.ERROR, logMessage);
            // REPORTER.error(t, GenericMessage.ERROR, logMessage);
        } else {
            REPORTER.error(t, GenericMessage.ERROR, logMessage);
        }
    }

    //
    // Finding
    //

    private ServiceMetadata getHighestPriority(List<ServiceMetadata> all) {
        ServiceMetadata highestPriorityProvider = null;
        int highestPriority = -3;
        for (ServiceMetadata provider : all) {
            int priority = provider.getPriority();
            if (priority > highestPriority) {
                highestPriority = priority;
                highestPriorityProvider = provider;
            }
        }
        return highestPriorityProvider;
    }

    private List<ServiceMetadata> internalFindAllProviders(Class<? extends ServiceProvider> serviceType, Predicate<ServiceMetadata> capabilityPredicate, SPLBranch previous) {
        REPORTER.trace("[finding] layer=\"" + name + "\", service=\"" + serviceType.getSimpleName() + "\"");
        List<ServiceMetadata> found = new ArrayList<>();

        addAllToList(findProvidersInBranches(serviceType, capabilityPredicate, 0), found);

        if (parent != null && parent != previous) {
            // Go towards root
            addAllToList(parent.internalFindAllProviders(serviceType, capabilityPredicate, this), found);
        }

        return found;
    }

    private List<ServiceMetadata> findProvidersInBranches(Class<? extends ServiceProvider> serviceType, Predicate<ServiceMetadata> capabilityPredicate, int depth) {
        List<ServiceMetadata> found = new ArrayList<>();

        Set<ServiceMetadata> byType = providersByServiceType.get(serviceType);

        if (byType != null) {
            for (ServiceMetadata provider : orderedProviders) {
                if (serviceType.isAssignableFrom(provider.getType())) {
                    if (!found.contains(provider)) {
                        if (capabilityPredicate == null) {
                            found.add(provider);
                            reportFound(serviceType, provider);
                        } else {
                            if (capabilityPredicate.test(provider)) {
                                found.add(provider);
                                reportFound(serviceType, provider);
                            }
                        }
                    }
                }
            }
        }

        for (SPLBranch layer : namedChildren.values()) {
            if (layer.isPublic) {
                addAllToList(layer.findProvidersInBranches(serviceType, capabilityPredicate, depth + 1), found);
            }
        }

        return found;
    }

    private void addAllToList(List<ServiceMetadata> add, List<ServiceMetadata> list) {
        for (ServiceMetadata item : add) {
            if (!list.contains(item)) {
                list.add(item);
            }
        }
    }

    /// Returns a list of service types in this layer.
    private Collection<Class<ServiceProvider>> getServiceTypes() {
        return providersByServiceType.keySet();
    }

    private Collection<ServiceMetadata> getServices() {
        return servicesByFqcn.values();
    }

    //
    // Diagnostics
    //

    protected void reportFound(Class<? extends ServiceProvider> serviceType, ServiceMetadata provider) {
        REPORTER.trace("Found " + serviceType.getSimpleName() + ": layer=\"" + name + "\", provider=\"" + provider.getType().getName() + "\"" +
            (provider.getJarPath() == null ? "" : ", jar=\"" + provider.getJarPath() + "\""));
    }

    protected void reportResolved(Class<? extends ServiceProvider> serviceType, Predicate<ServiceMetadata> capabilityPredicate, ServiceMetadata provider) {
        // TODO: A way of getting query from predicate, and report it
        if (provider == null) {
            REPORTER.trace("Unresolved " + serviceType.getSimpleName());
        } else {
            REPORTER.debug("Resolved " + serviceType.getSimpleName() + ": layer=\"" + name + "\", provider=\"" + provider.getType().getName() + "\"" +
                (provider.getJarPath() == null ? "" : ", jar=\"" + provider.getJarPath() + "\""));
        }
    }

    protected static void bootError(Throwable e, ServiceMessage message, Object... details) {
        REPORTER.error(e, message, details);
    }

    protected static void bootWarning(ServiceMessage message, Object... details) {
        REPORTER.warn(message, details);
    }

    public void setParent(SPL parent) {
        throw new UnimplementedMethodException();
    }

    // public class VfsJarClassLoader extends ClassLoader {
    //     private final Path jarPath;
    //     public VfsJarClassLoader(Path jarPath, ClassLoader parent) {
    //         super(parent);
    //         this.jarPath = jarPath;
    //     }
    //     @Override
    //     protected Class<?> findClass(String name) throws ClassNotFoundException {
    //         // Convert FQCN to JAR entry path: com.example.Foo -> com/example/Foo.class
    //         String entryPath = name.replace('.', '/') + ".class";
    //         try (JarFile jar = JarFile.open(jarPath)) {
    //             JarEntry entry = jar.getJarEntry(entryPath);
    //             if (entry != null) {
    //                 try (InputStream in = jar.getInputStream(entry)) {
    //                     byte[] classBytes = in.readAllBytes();
    //                     return defineClass(name, classBytes, 0, classBytes.length);
    //                 }
    //             }
    //         } catch (IOException e) {
    //             throw new ClassNotFoundException("Failed to read class " + name + " from " + jarPath, e);
    //         }
    //         throw new ClassNotFoundException(name);
    //     }
    // }
}
