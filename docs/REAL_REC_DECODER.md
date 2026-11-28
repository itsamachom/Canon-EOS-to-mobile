# Verified recording payload (600D, supplied captures)

The two opt-in response files are 695,476 bytes each. Both start with a type-9 segment whose payload is 691,232 bytes. Header words (little-endian):

`10000422 000002d0 000001e0 00000000 00000000 000002d0 000001e0 00020003`

Pixel data begins after 32 payload bytes; pairs are U,Y0,V,Y1. U and V are SIGNED int8, Y unsigned full-range. Treating chroma as offset-128 produces visibly wrong colours. Decoder accepts only the exact validated geometry/packing and length; it does not extrapolate type-9 meaning to other cameras.

Original fixed-point conversion, clamped 0..255:

- R = Y + ((1436*V + 512) >> 10)
- G = Y - ((352*U + 731*V + 512) >> 10)
- B = Y + ((1815*U + 512) >> 10)

Independent reference decoded both captures to 720×480 and visually matched the user's scene. All Java ARGB pixels match the integer reference, CRC32 of little-endian ARGB words: 1736355565 and 1809880689. This is host/file replay, not a phone/USB speed or calibrated colour measurement.

Responses also include type 4/5/6/12/13/14/10/7/3/0 data. Their meaning is not inferred from sizes. They are not repurposed as exposure or ML values without documentation. The capture metadata reports shutterCode=0, apertureCode=0, isoCode=0 in both files. Decoder success does not make those exposure values available.

User binary files and reconstructed images are private local test material, excluded from Git and source ZIPs. Public tests include generated header/colour/bounds fixtures. Release replay requires the known private captures in the documented order; it is not a general arbitrary-file CLI assertion.
