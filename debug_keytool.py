import subprocess
import os

def run():
    keystore = "release-key.jks"
    password = "password"
    cmd = ["keytool", "-list", "-v", "-keystore", keystore, "-storepass", password]
    
    result = subprocess.run(cmd, capture_output=True, text=True, encoding='utf-8', errors='replace')
    print("STDOUT:")
    print(repr(result.stdout))
    print("STDERR:")
    print(repr(result.stderr))

if __name__ == "__main__":
    run()
