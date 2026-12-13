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

package io.github.qishr.cascara.common.service;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import io.github.qishr.cascara.common.annotation.ConfigExtends;
import io.github.qishr.cascara.common.annotation.ConfigNamespace;
import io.github.qishr.cascara.common.annotation.ConfigSetting;
import io.github.qishr.cascara.common.annotation.NonNull;
import io.github.qishr.cascara.common.util.Cascara;
import io.github.qishr.cascara.common.util.Config;

@ConfigExtends(Cascara.class)
@ConfigNamespace("cascara.spl")
public final class SplConfig extends Config {
    @ConfigSetting()
    private boolean discover = true;

    @ConfigSetting()
    private boolean scanClasses = true;

    @ConfigSetting()
    private boolean bootErrorsToConsole = false;

    @ConfigSetting()
    private boolean bootInfoToConsole = false;

    @ConfigSetting
    private boolean allowApiOverride = true; //TODO: should be false

    @ConfigSetting()
    private boolean verify = false;

    @ConfigSetting()
    private boolean verifyBoot = false;

    @ConfigSetting(name = "policy.check-expiry")
    private boolean policyCheckExpiry = false;

    @ConfigSetting(name = "policy.require-signed")
    private boolean policyRequireSigned = false;

    @ConfigSetting(name = "policy.require-signed-classes")
    private boolean policyRequireSignedClasses = false;

    @ConfigSetting(name = "provider")
    private Map<String,String> preferredProviders = new HashMap<>();

    @NonNull
    public static SplConfig get() {
        return get(SplConfig.class);
    }

    @NonNull
    public static SplConfig get(InputStream stream) {
        return get(SplConfig.class, stream);
    }

    public boolean isDiscoveryEnabled() {
        return discover;
    }

    public boolean isScanClassesEnabled() {
        return scanClasses;
    }

    public boolean bootErrorsToConsole() {
        return bootErrorsToConsole;
    }

    public boolean bootInfoToConsole() {
        return bootInfoToConsole;
    }

    public boolean allowApiOverride() {
        return allowApiOverride;
    }

    public boolean isVerifyEnabled() {
        return verify;
    }

    public boolean isVerifyBootEnabled() {
        return verifyBoot;
    }

    public boolean policyCheckExpiry() {
        return policyCheckExpiry;
    }

    public boolean policyRequireSigned() {
        return policyRequireSigned;
    }

    public boolean policyRequireSignedClasses() {
        return policyRequireSignedClasses;
    }

    public String getPreferredProvider(String serviceName) {
        return preferredProviders.get(serviceName);
    }

    public Map<String,String> getPreferredProviders() {
        return preferredProviders;
    }
}
