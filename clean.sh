#!/bin/bash

# Removes Eclipse JDT files

find . -name ".project" -o -name ".classpath" -o -name ".settings" | xargs rm -rf